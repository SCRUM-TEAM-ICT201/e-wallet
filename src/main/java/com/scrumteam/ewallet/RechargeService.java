package com.scrumteam.ewallet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Gère les demandes de recharge fictive des clients
 * ainsi que leur traitement par les administrateurs.
 */
@Service
public class RechargeService {

    private final RechargeRequestRepository rechargeRepository;
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

    // Solde maximal accepté par la colonne DECIMAL(19,2).
    private static final BigDecimal MAX_BALANCE =
        new BigDecimal("99999999999999999.99");

    // Injection des repositories.
    public RechargeService(
            RechargeRequestRepository rechargeRepository,
            WalletRepository walletRepository,
            UserRepository userRepository) {

        this.rechargeRepository = rechargeRepository;
        this.walletRepository = walletRepository;
        this.userRepository = userRepository;
    }
    /**
     * Permet à un client de demander une recharge.
     * Une seule demande en attente par portefeuille.
     */
    @Transactional
    public RechargeRequest demanderRecharge(
            String identifiant,
            Currency currency,
            BigDecimal amount) {

        // Vérification du client.
        User client = verifierUtilisateur(
            identifiant, Role.CLIENT
        );

        if (currency == null) {
            throw new IllegalArgumentException(
                "La devise est obligatoire"
            );
        }

        // Recherche du portefeuille du client.
        Wallet wallet = walletRepository
            .findByUserIdAndCurrency(client.getId(), currency)
            .orElseThrow(() -> new IllegalArgumentException(
                "Portefeuille introuvable"
            ));

        // Verrouillage pour éviter les demandes simultanées.
        wallet = walletRepository
            .findByIdForUpdate(wallet.getId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Portefeuille introuvable"
            ));

        // Vérification du montant et des décimales.
        RechargeRequest demande =
            new RechargeRequest(wallet, amount);

        // Vérification des demandes déjà en attente.
        if (rechargeRepository.existsByWallet_IdAndStatus(
                wallet.getId(),
                RechargeStatus.EN_ATTENTE)) {

            throw new IllegalStateException(
                "Vous avez déjà une demande de recharge "
                + "en attente pour cette devise. "
                + "Veuillez patienter."
            );
        }

        // Enregistrement de la nouvelle demande.
        return rechargeRepository.save(demande);
    }


    /**
     * Approuve une demande et crédite automatiquement
     * le portefeuille concerné.
     */
    @Transactional
    public void approuverRecharge(
            Long demandeId,
            String identifiantAdmin) {

        // Seul un administrateur actif peut approuver.
        User admin = verifierUtilisateur(
            identifiantAdmin, Role.ADMIN
        );

        // Verrouillage de la demande.
        RechargeRequest demande =
            rechercherDemandeVerrouillee(demandeId);

        // Verrouillage du portefeuille.
        Wallet wallet = walletRepository
            .findByIdForUpdate(demande.getWallet().getId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Portefeuille introuvable"
            ));

        // Vérification du propriétaire du portefeuille.
        if (wallet.getUser().getRole() != Role.CLIENT
                || wallet.getUser().getStatus()
                    != UserStatus.ACTIVE) {

            throw new IllegalStateException(
                "Le client n'est plus actif ou autorisé"
            );
        }

        // Calcul du nouveau solde.
        BigDecimal nouveauSolde =
            wallet.getBalance().add(demande.getAmount());

        // Protection contre le dépassement de capacité.
        if (nouveauSolde.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalStateException(
                "Le solde maximal autorisé serait dépassé"
            );
        }

        // Crédit du portefeuille.
        wallet.setBalance(nouveauSolde);

        // Enregistrement de la décision.
        demande.traiter(RechargeStatus.APPROUVEE, admin);

        walletRepository.save(wallet);
        rechargeRepository.save(demande);
    }

    /**
     * Refuse une demande sans modifier le portefeuille.
     */
    @Transactional
    public void refuserRecharge(
            Long demandeId,
            String identifiantAdmin) {

        User admin = verifierUtilisateur(
            identifiantAdmin, Role.ADMIN
        );

        RechargeRequest demande =
            rechercherDemandeVerrouillee(demandeId);

        demande.traiter(RechargeStatus.REFUSEE, admin);

        rechargeRepository.save(demande);
    }

    /**
     * Retourne les demandes du client connecté.
     */
    @Transactional(readOnly = true)
    public List<RechargeRequest> consulterMesDemandes(
            String identifiant) {

        User client = verifierUtilisateur(
            identifiant, Role.CLIENT
        );

        return rechargeRepository
            .findByWallet_User_IdOrderByCreatedAtDesc(
                client.getId()
            );
    }

    /**
     * Retourne toutes les demandes en attente.
     */
    @Transactional(readOnly = true)
    public List<RechargeRequest> consulterDemandesEnAttente(
            String identifiantAdmin) {

        verifierUtilisateur(identifiantAdmin, Role.ADMIN);

        return rechargeRepository
            .findByStatusOrderByCreatedAtDesc(
                RechargeStatus.EN_ATTENTE
            );
    }

    /**
     * Retourne l'historique global des demandes.
     */
    @Transactional(readOnly = true)
    public List<RechargeRequest> consulterToutesLesDemandes(
            String identifiantAdmin) {

        verifierUtilisateur(identifiantAdmin, Role.ADMIN);

        return rechargeRepository
            .findAllByOrderByCreatedAtDesc();
    }

    /**
     * Recherche et verrouille une demande.
     * Vérifie qu'elle n'a pas encore été traitée.
     */
    private RechargeRequest rechercherDemandeVerrouillee(
            Long demandeId) {

        if (demandeId == null) {
            throw new IllegalArgumentException(
                "Identifiant de demande obligatoire"
            );
        }

        RechargeRequest demande = rechargeRepository
            .findByIdForUpdate(demandeId)
            .orElseThrow(() -> new IllegalArgumentException(
                "Demande de recharge introuvable"
            ));

        if (demande.getStatus() != RechargeStatus.EN_ATTENTE) {
            throw new IllegalStateException(
                "Cette demande a déjà été traitée"
            );
        }

        return demande;
    }

    /**
     * Vérifie l'existence, le rôle et le statut
     * d'un utilisateur.
     */
    private User verifierUtilisateur(
            String identifiant,
            Role roleAttendu) {

        if (identifiant == null || identifiant.isBlank()) {
            throw new IllegalArgumentException(
                "Identifiant utilisateur obligatoire"
            );
        }

        User user = userRepository
            .findByEmailOrUsername(identifiant)
            .orElseThrow(() -> new IllegalArgumentException(
                "Utilisateur introuvable"
            ));

        if (user.getRole() != roleAttendu) {
            throw new IllegalStateException(
                "Vous n'êtes pas autorisé à effectuer cette opération"
            );
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalStateException(
                "Ce compte est inactif"
            );
        }

        return user;
    }
}