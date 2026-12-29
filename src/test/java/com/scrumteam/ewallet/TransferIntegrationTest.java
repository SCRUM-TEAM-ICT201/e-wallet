package com.scrumteam.ewallet;

import com.scrumteam.ewallet.service.rate.ExchangeRateService;
import com.scrumteam.ewallet.service.report.ReportService;
import com.scrumteam.ewallet.service.transfer.TransferService;
import com.scrumteam.ewallet.web.ReportView;
import com.scrumteam.ewallet.web.TransactionView;
import com.scrumteam.ewallet.web.TransactionView.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Tests métier complets : transferts, atomicité, commission marchand, taux et rapports. */
@SpringBootTest
@Transactional
class TransferIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransferService transferService;

    @Autowired
    private ExchangeRateService exchangeRateService;

    @Autowired
    private ReportService reportService;

    private User expediteur;
    private User beneficiaire;
    private User marchand;

    @BeforeEach
    void setup() {
        expediteur = userService.creerUtilisateur("Expediteur Test", "exp-test", "Test@2026", Role.CLIENT);
        beneficiaire = userService.creerUtilisateur("Beneficiaire Test", "ben-test", "Test@2026", Role.CLIENT);
        marchand = userService.creerUtilisateur("Marchand Test", "mer-test", "Test@2026", Role.MERCHANT);

        Wallet w = walletRepository.findByUserIdAndCurrency(expediteur.getId(), Currency.XAF).orElseThrow();
        w.setBalance(new BigDecimal("20000"));
        walletRepository.save(w);
    }

    @Test
    void transfertExempleTp_10000XafVersUsd_respecteArrondisEtSoldes() {
        TransactionView tx = transferService.transferer(
                "exp-test", "ben-test", Currency.XAF, Currency.USD, new BigDecimal("10000"));

        assertEquals(TransactionType.TRANSFER, tx.type());
        assertEquals(new BigDecimal("250"), tx.percentageFee());
        assertEquals(new BigDecimal("100"), tx.fixedFee());
        assertEquals(new BigDecimal("350"), tx.totalFee());
        assertEquals(new BigDecimal("67"), tx.taxAmount());
        assertEquals(new BigDecimal("10417"), tx.senderDebit());
        assertEquals(new BigDecimal("16.67"), tx.targetAmount());
        assertEquals(new BigDecimal("16.67"), tx.receiverCredit());
        assertNull(tx.commissionAmount());

        assertEquals(0, new BigDecimal("9583").compareTo(walletService.getSolde(expediteur.getId(), Currency.XAF)));
        assertEquals(0, new BigDecimal("16.67").compareTo(walletService.getSolde(beneficiaire.getId(), Currency.USD)));
    }

    @Test
    void paiementMarchand_deduitCommission1PourCentDuCreditMarchand() {
        TransactionView tx = transferService.transferer(
                "exp-test", "mer-test", Currency.XAF, Currency.USD, new BigDecimal("10000"));

        assertEquals(TransactionType.MERCHANT_PAYMENT, tx.type());
        assertEquals(0, new BigDecimal("1").compareTo(tx.commissionRate()));
        assertEquals(new BigDecimal("0.17"), tx.commissionAmount());
        assertEquals(new BigDecimal("16.50"), tx.receiverCredit());

        assertEquals(0, new BigDecimal("16.50").compareTo(walletService.getSolde(marchand.getId(), Currency.USD)));
    }

    @Test
    void soldeInsuffisant_echoueSansModifierAucunSolde() {
        BigDecimal soldeExpAvant = walletService.getSolde(expediteur.getId(), Currency.XAF);
        BigDecimal soldeBenAvant = walletService.getSolde(beneficiaire.getId(), Currency.USD);

        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferer("exp-test", "ben-test", Currency.XAF, Currency.USD, new BigDecimal("25000")));

        assertEquals(0, soldeExpAvant.compareTo(walletService.getSolde(expediteur.getId(), Currency.XAF)));
        assertEquals(0, soldeBenAvant.compareTo(walletService.getSolde(beneficiaire.getId(), Currency.USD)));
    }

    @Test
    void miseAJourTaux_conserveHistoriqueEtSAppliqueAuxNouveauxTransferts() {
        int avant = exchangeRateService.getHistoriqueTaux(Currency.USD, Currency.XAF).size();
        exchangeRateService.modifierTaux(Currency.USD, Currency.XAF, new BigDecimal("500"), "admin");
        int apres = exchangeRateService.getHistoriqueTaux(Currency.USD, Currency.XAF).size();

        assertEquals(avant + 1, apres);
        assertEquals(0, new BigDecimal("500").compareTo(exchangeRateService.getTaux(Currency.USD, Currency.XAF)));

        TransactionView tx = transferService.transferer(
                "exp-test", "ben-test", Currency.XAF, Currency.USD, new BigDecimal("10000"));
        assertEquals(new BigDecimal("20.00"), tx.receiverCredit());
    }

    @Test
    void rapportJournalier_agregeTransactionsFraisTaxesCommissions() {
        transferService.transferer("exp-test", "mer-test", Currency.XAF, Currency.USD, new BigDecimal("10000"));
        LocalDate aujourdHui = LocalDate.now();
        ReportView rapport = reportService.genererRapport(aujourdHui, aujourdHui);

        assertEquals(1, rapport.transactionCount());
        ReportView.Line ligneXaf = rapport.lines().stream()
                .filter(l -> l.currency() == Currency.XAF).findFirst().orElseThrow();
        ReportView.Line ligneUsd = rapport.lines().stream()
                .filter(l -> l.currency() == Currency.USD).findFirst().orElseThrow();

        assertEquals(1, ligneXaf.transactionCount());
        assertEquals(new BigDecimal("10000"), ligneXaf.sourceAmount());
        assertEquals(new BigDecimal("350"), ligneXaf.fees());
        assertEquals(new BigDecimal("67"), ligneXaf.taxes());
        assertEquals(new BigDecimal("0.17"), ligneUsd.commissions());
    }

    @Test
    void transfertXafAvecDecimales_refuse() {

        assertThrows(IllegalArgumentException.class, () ->
            transferService.transferer(
                "exp-test",
                "ben-test",
                Currency.XAF,
                Currency.XAF,
                new BigDecimal("100.50")
            )
        );

        assertEquals(0, new BigDecimal("20000").compareTo(
            walletService.getSolde(expediteur.getId(), Currency.XAF)
        ));

        assertEquals(0, BigDecimal.ZERO.compareTo(
            walletService.getSolde(beneficiaire.getId(), Currency.XAF)
        ));
    }

    @Test
    void transfertUsdAvecTroisDecimales_refuse() {

        Wallet wallet = walletRepository
            .findByUserIdAndCurrency(expediteur.getId(), Currency.USD)
            .orElseThrow();

        wallet.setBalance(new BigDecimal("100"));
        walletRepository.save(wallet);

        assertThrows(IllegalArgumentException.class, () ->
            transferService.transferer(
                "exp-test",
                "ben-test",
                Currency.USD,
                Currency.USD,
                new BigDecimal("10.125")
            )
        );

        assertEquals(0, new BigDecimal("100").compareTo(
            walletService.getSolde(expediteur.getId(), Currency.USD)
        ));
    }

    @Test
    void conversionNulle_refuseSansModifierLesSoldes() {

        assertThrows(IllegalArgumentException.class, () ->
            transferService.transferer(
                "exp-test",
                "ben-test",
                Currency.XAF,
                Currency.USD,
                BigDecimal.ONE
            )
        );

        assertEquals(0, new BigDecimal("20000").compareTo(
            walletService.getSolde(expediteur.getId(), Currency.XAF)
        ));

        assertEquals(0, BigDecimal.ZERO.compareTo(
            walletService.getSolde(beneficiaire.getId(), Currency.USD)
        ));

        assertTrue(
            transferService.getHistorique(
                expediteur.getId(), null, null, null
            ).isEmpty()
        );
    }

    @Test
    void montantsInvalides_refuses() {

        BigDecimal[] montants = {
            null,
            BigDecimal.ZERO,
            new BigDecimal("-1000")
        };

        for (BigDecimal montant : montants) {

            assertThrows(IllegalArgumentException.class, () ->
                transferService.transferer(
                    "exp-test",
                    "ben-test",
                    Currency.XAF,
                    Currency.XAF,
                    montant
                )
            );
        }

        assertEquals(0, new BigDecimal("20000").compareTo(
            walletService.getSolde(expediteur.getId(), Currency.XAF)
        ));
    }

    @Test
    void depassementSoldeMaximal_refuseSansDebit() {

        Wallet wallet = walletRepository
            .findByUserIdAndCurrency(beneficiaire.getId(), Currency.XAF)
            .orElseThrow();

        BigDecimal soldeInitial =
            new BigDecimal("99999999999999999");

        wallet.setBalance(soldeInitial);
        walletRepository.save(wallet);

        assertThrows(IllegalArgumentException.class, () ->
            transferService.transferer(
                "exp-test",
                "ben-test",
                Currency.XAF,
                Currency.XAF,
                new BigDecimal("1000")
            )
        );

        // L'expéditeur ne doit subir aucun débit.
        assertEquals(0, new BigDecimal("20000").compareTo(
            walletService.getSolde(expediteur.getId(), Currency.XAF)
        ));

        // Le bénéficiaire doit conserver son ancien solde.
        assertEquals(0, soldeInitial.compareTo(
            walletService.getSolde(beneficiaire.getId(), Currency.XAF)
        ));

        // Aucune transaction ne doit être enregistrée.
        assertTrue(
            transferService.getHistorique(
                expediteur.getId(), null, null, null
            ).isEmpty()
        );
    }
}
