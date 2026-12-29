package com.scrumteam.ewallet.service.transfer;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.Role;
import com.scrumteam.ewallet.User;
import com.scrumteam.ewallet.UserRepository;
import com.scrumteam.ewallet.UserStatus;
import com.scrumteam.ewallet.Wallet;
import com.scrumteam.ewallet.WalletRepository;
import com.scrumteam.ewallet.model.Transaction;
import com.scrumteam.ewallet.repository.TransactionRepository;
import com.scrumteam.ewallet.service.calcul.CurrencyConversionService;
import com.scrumteam.ewallet.service.calcul.Frais;
import com.scrumteam.ewallet.service.calcul.FraisCalculator;
import com.scrumteam.ewallet.service.calcul.MoneyUtils;
import com.scrumteam.ewallet.service.calcul.TaxeCalculator;
import com.scrumteam.ewallet.service.rate.ExchangeRateService;
import com.scrumteam.ewallet.web.TransactionView;
import com.scrumteam.ewallet.web.TransactionView.TransactionType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Service métier de transfert multi-devises et paiement marchand (FR-03 à FR-09). */
@Service
public class TransferService {

    private static final BigDecimal CENT = new BigDecimal("100");

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final ExchangeRateService exchangeRateService;
    private final FraisCalculator fraisCalculator;
    private final TaxeCalculator taxeCalculator;
    private final CurrencyConversionService conversionService;
    private final BigDecimal merchantCommissionRate;

    public TransferService(
            UserRepository userRepository,
            WalletRepository walletRepository,
            TransactionRepository transactionRepository,
            ExchangeRateService exchangeRateService,
            @Value("${ewallet.tax-rate:0.1925}") BigDecimal taxRate,
            @Value("${ewallet.merchant-commission-rate:0.01}") BigDecimal merchantCommissionRate) {
        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.exchangeRateService = exchangeRateService;
        this.fraisCalculator = new FraisCalculator();
        this.taxeCalculator = new TaxeCalculator(taxRate);
        this.conversionService = new CurrencyConversionService();
        // La commission doit être comprise entre 0 % et 100 %.
        if (merchantCommissionRate == null
                || merchantCommissionRate.signum() < 0
                || merchantCommissionRate.compareTo(BigDecimal.ONE) > 0) {

            throw new IllegalArgumentException(
                    "Le taux de commission marchande doit être compris "
                            + "entre 0 et 1."
            );
        }

        this.merchantCommissionRate = merchantCommissionRate;
    }

    /** Exécute un transfert atomique entre deux portefeuilles. */
    @Transactional
    public TransactionView transferer(
            String expediteurIdentifiant,
            String destinataireIdentifiant,
            Currency deviseSource,
            Currency deviseCible,
            BigDecimal montantSource) {

        Objects.requireNonNull(deviseSource, "La devise source est obligatoire.");
        Objects.requireNonNull(deviseCible, "La devise cible est obligatoire.");

        // Vérifier que le montant est renseigné et strictement positif.
        if (montantSource == null || montantSource.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Saisissez un montant supérieur à zéro."
            );
        }

        // Refuser les montants dépassant la capacité maximale.
        if (montantSource.compareTo(Wallet.MAX_BALANCE) > 0) {
            throw new IllegalArgumentException(
                    "Le montant dépasse la limite autorisée."
            );
        }
        // Vérifier la précision du montant saisi selon la devise.
        if (montantSource.stripTrailingZeros().scale()
                > deviseSource.getFractionDigits()) {

            throw new IllegalArgumentException(
                    deviseSource == Currency.XAF
                            ? "Le montant en XAF ne doit pas contenir de décimales."
                            : "Le montant en " + deviseSource
                            + " ne doit pas dépasser deux décimales."
            );
        }

        User expediteur = userRepository.findByEmailOrUsername(expediteurIdentifiant)
                .orElseThrow(() -> new IllegalArgumentException("Expéditeur introuvable."));

        User destinataire = userRepository.findByEmailOrUsername(destinataireIdentifiant)
                .orElseThrow(() -> new IllegalArgumentException("Aucun compte ne correspond à ce destinataire."));

        if (expediteur.getId().equals(destinataire.getId())) {
            throw new IllegalArgumentException("Vous ne pouvez pas vous envoyer de l'argent à vous-même.");
        }
        if (expediteur.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException("Votre compte est inactif.");
        }
        if (destinataire.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException("Le compte du destinataire est inactif.");
        }

        BigDecimal montantArrondi = MoneyUtils.arrondir(montantSource, deviseSource);
        if (montantArrondi.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le montant après arrondi doit être supérieur à zéro.");
        }

        TransactionType type = destinataire.getRole() == Role.MERCHANT
                ? TransactionType.MERCHANT_PAYMENT
                : TransactionType.TRANSFER;

        BigDecimal tauxXafParUniteSource = exchangeRateService.getTauxXafParUnite(deviseSource);
        Frais frais = fraisCalculator.calculerFrais(montantArrondi, deviseSource, tauxXafParUniteSource);
        BigDecimal percentageFee = MoneyUtils.arrondir(frais.proportionnels(), deviseSource);
        BigDecimal fixedFee = MoneyUtils.arrondir(frais.fixes(), deviseSource);
        // Le total doit correspondre à la somme des frais facturés.
        BigDecimal totalFee = percentageFee.add(fixedFee);

        BigDecimal taxRatePercent = taxeCalculator.getTauxTaxe().multiply(CENT).stripTrailingZeros();
        BigDecimal taxAmount = taxeCalculator.calculerTaxe(totalFee, deviseSource);
        BigDecimal senderDebit = MoneyUtils.arrondir(montantArrondi.add(totalFee).add(taxAmount), deviseSource);

        BigDecimal exchangeRateUsed;
        BigDecimal targetAmountRaw;
        if (deviseSource == deviseCible) {
            exchangeRateUsed = null;
            targetAmountRaw = montantArrondi;
        } else {
            BigDecimal directRate = exchangeRateService.getTaux(deviseSource, deviseCible);
            targetAmountRaw = conversionService.convertirAvecTauxDirect(
                    montantArrondi, deviseSource, deviseCible, directRate);
            // Enregistrer le taux réellement utilisé pour la conversion.
            if (deviseSource == Currency.XAF) {

                // Conserver la convention : 1 devise étrangère = n XAF.
                exchangeRateUsed = BigDecimal.ONE.divide(
                        directRate,
                        MoneyUtils.CALCULATION_SCALE,
                        MoneyUtils.ROUNDING_MODE
                );

            } else {

                // Le taux direct correspond déjà à la convention du reçu.
                exchangeRateUsed = directRate;
            }
        }
        BigDecimal targetAmount = MoneyUtils.arrondir(targetAmountRaw, deviseCible);

        // Refuser une conversion donnant un montant nul.
        if (targetAmount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Le montant est trop faible pour être converti en "
                            + deviseCible + ". Augmentez le montant à envoyer."
            );
        }

        BigDecimal commissionRatePercent = null;
        BigDecimal commissionAmount = null;
        BigDecimal receiverCredit = targetAmount;
        if (type == TransactionType.MERCHANT_PAYMENT) {
            commissionRatePercent = merchantCommissionRate.multiply(CENT).stripTrailingZeros();
            commissionAmount = MoneyUtils.arrondir(targetAmount.multiply(merchantCommissionRate), deviseCible);
            receiverCredit = MoneyUtils.arrondir(targetAmount.subtract(commissionAmount), deviseCible);
        }
        // Garantir un crédit strictement positif au destinataire.
        if (receiverCredit.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Le montant crédité au destinataire doit être supérieur à zéro."
            );
        }

        // Vérifier la capacité des colonnes monétaires.
        if (montantArrondi.compareTo(Wallet.MAX_BALANCE) > 0
                || targetAmount.compareTo(Wallet.MAX_BALANCE) > 0
                || senderDebit.compareTo(Wallet.MAX_BALANCE) > 0
                || receiverCredit.compareTo(Wallet.MAX_BALANCE) > 0) {

            throw new IllegalArgumentException(
                    "Le montant de la transaction dépasse la limite autorisée."
            );
        }


        // Récupérer uniquement les identifiants des portefeuilles.
        Long sourceWalletId = walletRepository
                .findWalletId(expediteur.getId(), deviseSource)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Portefeuille source introuvable."
                ));

        Long targetWalletId = walletRepository
                .findWalletId(destinataire.getId(), deviseCible)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Portefeuille destinataire introuvable."
                ));

        // Verrouiller les portefeuilles dans un ordre déterministe.
        Wallet firstLock = walletRepository.findByIdForUpdate(
                Math.min(sourceWalletId, targetWalletId))
                .orElseThrow();

        Wallet secondLock = walletRepository.findByIdForUpdate(
                Math.max(sourceWalletId, targetWalletId))
                .orElseThrow();

        // Identifier les portefeuilles après verrouillage.
        Wallet sourceWallet = firstLock.getId().equals(sourceWalletId)
                ? firstLock : secondLock;

        Wallet targetWallet = firstLock.getId().equals(targetWalletId)
                ? firstLock : secondLock;


        if (sourceWallet.getBalance().compareTo(senderDebit) < 0) {
            throw new IllegalArgumentException(
                    "Solde insuffisant (" + sourceWallet.getBalance().toPlainString()
                            + " " + deviseSource + " disponible, "
                            + senderDebit.toPlainString() + " " + deviseSource + " requis).");
        }

        // Calculer les nouveaux soldes.
        BigDecimal nouveauSoldeSource =
                sourceWallet.getBalance().subtract(senderDebit);

        BigDecimal nouveauSoldeCible =
                targetWallet.getBalance().add(receiverCredit);

        // Vérifier le solde maximal du destinataire.
        if (nouveauSoldeCible.compareTo(Wallet.MAX_BALANCE) > 0) {
            throw new IllegalArgumentException(
                    "Le portefeuille du destinataire dépasserait "
                            + "le solde maximal autorisé."
            );
        }

        // Appliquer le débit et le crédit.
        sourceWallet.setBalance(nouveauSoldeSource);
        targetWallet.setBalance(nouveauSoldeCible);
        Transaction saved = transactionRepository.save(new Transaction(
                expediteur,
                destinataire,
                type,
                montantArrondi,
                deviseSource,
                targetAmount,
                deviseCible,
                exchangeRateUsed,
                percentageFee,
                fixedFee,
                totalFee,
                taxRatePercent,
                taxAmount,
                commissionRatePercent,
                commissionAmount,
                senderDebit,
                receiverCredit,
                Transaction.Status.COMPLETED,
                LocalDateTime.now()));

        return toView(saved, expediteur.getId());
    }

    @Transactional(readOnly = true)
    public List<TransactionView> getHistorique(Long userId, TransactionType type, LocalDate du, LocalDate au) {
        return transactionRepository.findBySenderIdOrReceiverIdOrderByCreatedAtDescIdDesc(userId, userId)
                .stream()
                .filter(t -> type == null || t.getTransactionType() == type)
                .filter(t -> du == null || !t.getCreatedAt().toLocalDate().isBefore(du))
                .filter(t -> au == null || !t.getCreatedAt().toLocalDate().isAfter(au))
                .map(t -> toView(t, userId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionView> getRecentes(Long userId, int limit) {
        return transactionRepository.findBySenderIdOrReceiverIdOrderByCreatedAtDescIdDesc(userId, userId)
                .stream()
                .limit(limit)
                .map(t -> toView(t, userId))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<TransactionView> getRecu(Long transactionId, Long userId) {
        return transactionRepository.findById(transactionId)
                .filter(t -> t.getSender().getId().equals(userId) || t.getReceiver().getId().equals(userId))
                .map(t -> toView(t, userId));
    }

    @Transactional(readOnly = true)
    public List<TransactionView> getPaiementsMarchand(Long merchantId) {
        return transactionRepository
                .findByReceiverIdAndTransactionTypeOrderByCreatedAtDescIdDesc(
                        merchantId, TransactionType.MERCHANT_PAYMENT)
                .stream()
                .map(t -> toView(t, merchantId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getDestinatairesRecents(Long userId) {
        return transactionRepository.findBySenderIdOrderByCreatedAtDescIdDesc(userId)
                .stream()
                .map(t -> t.getReceiver().getEmailOrUsername())
                .distinct()
                .limit(5)
                .toList();
    }

    public BigDecimal getTaxRatePercent() {
        return taxeCalculator.getTauxTaxe().multiply(CENT).stripTrailingZeros();
    }

    public BigDecimal getCommissionRatePercent() {
        return merchantCommissionRate.multiply(CENT).stripTrailingZeros();
    }

    private TransactionView toView(Transaction t, Long currentUserId) {
        return new TransactionView(
                t.getId(),
                t.getCreatedAt(),
                t.getTransactionType(),
                t.getSender().getEmailOrUsername(),
                t.getReceiver().getEmailOrUsername(),
                t.getSourceAmount(),
                t.getSourceCurrency(),
                t.getTargetAmount(),
                t.getTargetCurrency(),
                t.getExchangeRateUsed(),
                t.getPercentageFee(),
                t.getFixedFee(),
                t.getTotalFee(),
                t.getTaxRate(),
                t.getTaxAmount(),
                t.getCommissionRate(),
                t.getCommissionAmount(),
                t.getSenderDebit(),
                t.getReceiverCredit(),
                t.getReceiver().getId().equals(currentUserId));
    }
}
