
package com.scrumteam.ewallet;

import com.scrumteam.ewallet.service.transfer.TransferService;
import com.scrumteam.ewallet.web.TransactionView;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Vérifie la sécurité des opérations financières simultanées.
 */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:ewallet_concurrency_test",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
class ConcurrencyIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransferService transferService;

    @Autowired
    private RechargeService rechargeService;

    @Autowired
    private RechargeRequestRepository rechargeRepository;

    private User expediteur;
    private User beneficiaire;
    private User autreClient;
    private User admin;

    private String idExpediteur;
    private String idBeneficiaire;
    private String idAutreClient;
    private String idAdmin;

    @BeforeEach
    void initialiser() {

        // Identifiants uniques pour isoler chaque test.
        String suffixe = UUID.randomUUID()
            .toString().substring(0, 8);

        idExpediteur = "exp_" + suffixe;
        idBeneficiaire = "ben_" + suffixe;
        idAutreClient = "autre_" + suffixe;
        idAdmin = "admin_" + suffixe;

        expediteur = userService.creerUtilisateur(
            "Expediteur Test", idExpediteur,
            "Test@2026", Role.CLIENT
        );

        beneficiaire = userService.creerUtilisateur(
            "Beneficiaire Test", idBeneficiaire,
            "Test@2026", Role.CLIENT
        );

        autreClient = userService.creerUtilisateur(
            "Autre Client", idAutreClient,
            "Test@2026", Role.CLIENT
        );

        admin = userService.creerUtilisateur(
            "Admin Test", idAdmin,
            "Test@2026", Role.ADMIN
        );

        alimenterPortefeuille(expediteur, "20000");
        alimenterPortefeuille(autreClient, "20000");
    }

    // Initialise le solde d'un portefeuille XAF.
    private void alimenterPortefeuille(
            User user, String montant) {

        Wallet wallet = walletRepository
            .findByUserIdAndCurrency(
                user.getId(), Currency.XAF
            )
            .orElseThrow();

        wallet.setBalance(new BigDecimal(montant));
        walletRepository.saveAndFlush(wallet);
    }

    // Vérifie le solde réellement enregistré.
    private void verifierSolde(
            User user, String montant) {

        assertEquals(
            0,
            new BigDecimal(montant).compareTo(
                walletService.getSolde(
                    user.getId(), Currency.XAF
                )
            )
        );
    }

    /**
     * Deux transferts simultanés ne doivent pas
     * permettre de dépenser deux fois le même solde.
     */
    @Test
    void transfertsSimultanes_soldeInsuffisant()
            throws Exception {

        ExecutorService executor =
            Executors.newFixedThreadPool(2);

        CountDownLatch depart = new CountDownLatch(1);

        Callable<Boolean> transfert = () -> {

            depart.await();

            try {

                transferService.transferer(
                    idExpediteur,
                    idBeneficiaire,
                    Currency.XAF,
                    Currency.XAF,
                    new BigDecimal("15000")
                );

                return true;

            } catch (IllegalArgumentException e) {

                assertTrue(
                    e.getMessage().contains("Solde insuffisant")
                );

                return false;
            }
        };

        try {

            Future<Boolean> premier =
                executor.submit(transfert);

            Future<Boolean> second =
                executor.submit(transfert);

            depart.countDown();

            boolean resultat1 =
                premier.get(15, TimeUnit.SECONDS);

            boolean resultat2 =
                second.get(15, TimeUnit.SECONDS);

            // Un seul transfert doit réussir.
            assertNotEquals(resultat1, resultat2);

            verifierSolde(expediteur, "4434");
            verifierSolde(beneficiaire, "15000");

            // Une seule transaction doit être enregistrée.
            assertEquals(
                1,
                transferService.getHistorique(
                    expediteur.getId(), null, null, null
                ).size()
            );

        } finally {

            executor.shutdownNow();
        }
    }

    /**
     * Deux crédits simultanés doivent être
     * intégralement enregistrés.
     */
    @Test
    void creditsSimultanes_aucunCreditPerdu()
            throws Exception {

        ExecutorService executor =
            Executors.newFixedThreadPool(2);

        CountDownLatch depart = new CountDownLatch(1);

        try {

            Future<TransactionView> premier =
                executor.submit(() -> {

                    depart.await();

                    return transferService.transferer(
                        idExpediteur,
                        idBeneficiaire,
                        Currency.XAF,
                        Currency.XAF,
                        new BigDecimal("5000")
                    );
                });

            Future<TransactionView> second =
                executor.submit(() -> {

                    depart.await();

                    return transferService.transferer(
                        idAutreClient,
                        idBeneficiaire,
                        Currency.XAF,
                        Currency.XAF,
                        new BigDecimal("5000")
                    );
                });

            depart.countDown();

            TransactionView tx1 =
                premier.get(15, TimeUnit.SECONDS);

            TransactionView tx2 =
                second.get(15, TimeUnit.SECONDS);

            assertNotNull(tx1.id());
            assertNotNull(tx2.id());

            assertNotEquals(tx1.id(), tx2.id());

            verifierSolde(beneficiaire, "10000");

            verifierSolde(expediteur, "14732");
            verifierSolde(autreClient, "14732");

            assertEquals(
                2,
                transferService.getHistorique(
                    beneficiaire.getId(), null, null, null
                ).size()
            );

        } finally {

            executor.shutdownNow();
        }
    }

    /**
     * Une recharge et un transfert simultanés
     * doivent produire un solde final exact.
     */
    @Test
    void rechargeEtTransfertSimultanes_soldeExact()
            throws Exception {

        RechargeRequest demande =
            rechargeService.demanderRecharge(
                idExpediteur,
                Currency.XAF,
                new BigDecimal("50000")
            );

        Long demandeId = demande.getId();

        ExecutorService executor =
            Executors.newFixedThreadPool(2);

        CountDownLatch depart = new CountDownLatch(1);

        try {

            Future<?> recharge =
                executor.submit(() -> {

                    depart.await();

                    rechargeService.approuverRecharge(
                        demandeId,
                        idAdmin
                    );

                    return null;
                });

            Future<TransactionView> transfert =
                executor.submit(() -> {

                    depart.await();

                    return transferService.transferer(
                        idExpediteur,
                        idBeneficiaire,
                        Currency.XAF,
                        Currency.XAF,
                        new BigDecimal("10000")
                    );
                });

            depart.countDown();

            recharge.get(15, TimeUnit.SECONDS);

            TransactionView transaction =
                transfert.get(15, TimeUnit.SECONDS);

            assertNotNull(transaction.id());

            verifierSolde(expediteur, "59583");
            verifierSolde(beneficiaire, "10000");

            assertEquals(
                RechargeStatus.APPROUVEE,
                rechargeRepository.findById(demandeId)
                    .orElseThrow()
                    .getStatus()
            );

        } finally {

            executor.shutdownNow();
        }
    }
}
