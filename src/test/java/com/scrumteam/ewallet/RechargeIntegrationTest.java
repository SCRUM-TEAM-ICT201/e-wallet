package com.scrumteam.ewallet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:ewallet_recharge_test",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
class RechargeIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private RechargeService rechargeService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private RechargeRequestRepository rechargeRepository;

    private User client;
    private User admin;

    private String clientIdentifiant;
    private String adminIdentifiant;

    @BeforeEach
    void initialiser() {

        // Identifiants uniques pour isoler les tests.
        String suffixe = UUID.randomUUID()
            .toString().substring(0, 8);

        clientIdentifiant = "client_" + suffixe;
        adminIdentifiant = "admin_" + suffixe;

        client = userService.creerUtilisateur(
            "Client Test",
            clientIdentifiant,
            "Test@2026",
            Role.CLIENT
        );

        admin = userService.creerUtilisateur(
            "Admin Test",
            adminIdentifiant,
            "Test@2026",
            Role.ADMIN
        );
    }

    /**
     * Vérifie le solde réellement enregistré dans H2.
     */
    private void verifierSolde(
            Currency currency, String montant) {

        BigDecimal solde = walletService
            .getSoldes(client.getId())
            .get(currency);

        assertEquals(
            0,
            solde.compareTo(new BigDecimal(montant))
        );
    }

    /**
     * Crée une demande de recharge en XAF.
     */
    private RechargeRequest creerDemande() {

        return rechargeService.demanderRecharge(
            clientIdentifiant,
            Currency.XAF,
            new BigDecimal("50000")
        );
    }

    /**
     * Vérifie le cycle complet d'une recharge.
     */
    @Test
    void testRechargeComplete() {

        verifierSolde(Currency.XAF, "0");

        RechargeRequest demande = creerDemande();

        assertNotNull(demande.getId());

        assertEquals(
            RechargeStatus.EN_ATTENTE,
            demande.getStatus()
        );

        // Aucun crédit avant approbation.
        verifierSolde(Currency.XAF, "0");

        rechargeService.approuverRecharge(
            demande.getId(),
            adminIdentifiant
        );

        // Vérification du nouveau solde dans H2.
        verifierSolde(Currency.XAF, "50000");

        RechargeRequest resultat = rechargeRepository
            .findById(demande.getId())
            .orElseThrow();

        assertEquals(
            RechargeStatus.APPROUVEE,
            resultat.getStatus()
        );

        assertNotNull(resultat.getProcessedAt());
        assertNotNull(resultat.getProcessedBy());
    }

    /**
     * Vérifie qu'un refus ne modifie pas le solde.
     */
    @Test
    void testRefusRecharge() {

        RechargeRequest demande = creerDemande();

        rechargeService.refuserRecharge(
            demande.getId(),
            adminIdentifiant
        );

        verifierSolde(Currency.XAF, "0");

        assertEquals(
            RechargeStatus.REFUSEE,
            rechargeRepository
                .findById(demande.getId())
                .orElseThrow()
                .getStatus()
        );
    }

    /**
     * Vérifie qu'une recharge ne peut être créditée deux fois.
     */
    @Test
    void testDoubleApprobation() {

        RechargeRequest demande = creerDemande();

        rechargeService.approuverRecharge(
            demande.getId(),
            adminIdentifiant
        );

        assertThrows(
            IllegalStateException.class,
            () -> rechargeService.approuverRecharge(
                demande.getId(),
                adminIdentifiant
            )
        );

        verifierSolde(Currency.XAF, "50000");
    }

    /**
     * Vérifie la précision des montants en USD.
     */
    @Test
    void testRechargeUSD() {

        RechargeRequest demande =
            rechargeService.demanderRecharge(
                clientIdentifiant,
                Currency.USD,
                new BigDecimal("125.75")
            );

        rechargeService.approuverRecharge(
            demande.getId(),
            adminIdentifiant
        );

        verifierSolde(Currency.USD, "125.75");

        // Les autres devises restent inchangées.
        verifierSolde(Currency.XAF, "0");
        verifierSolde(Currency.EUR, "0");
    }

    /**
     * Le XAF ne doit pas accepter de montant fractionnaire.
     */
    @Test
    void testPrecisionXAF() {

        assertThrows(
            IllegalArgumentException.class,
            () -> rechargeService.demanderRecharge(
                clientIdentifiant,
                Currency.XAF,
                new BigDecimal("5000.50")
            )
        );

        verifierSolde(Currency.XAF, "0");
    }

    /**
     * Le dollar ne doit pas accepter plus de deux décimales.
     */
    @Test
    void testPrecisionUSD() {

        assertThrows(
            IllegalArgumentException.class,
            () -> rechargeService.demanderRecharge(
                clientIdentifiant,
                Currency.USD,
                new BigDecimal("125.758")
            )
        );

        verifierSolde(Currency.USD, "0");
    }

    /**
     * Vérifie l'isolation des historiques des clients.
     */
    @Test
    void testIsolationDesDemandes() {

        creerDemande();

        String autreIdentifiant =
            "autre_" + UUID.randomUUID()
                .toString().substring(0, 8);

        userService.creerUtilisateur(
            "Autre Client",
            autreIdentifiant,
            "Test@2026",
            Role.CLIENT
        );

        assertEquals(
            1,
            rechargeService.consulterMesDemandes(
                clientIdentifiant
            ).size()
        );

        assertTrue(
            rechargeService.consulterMesDemandes(
                autreIdentifiant
            ).isEmpty()
        );
    }

    /**
     * Vérifie deux approbations concurrentes
     * de la même demande.
     */
    @Test
    void testApprobationsSimultanees() throws Exception {

        RechargeRequest demande = creerDemande();
        Long demandeId = demande.getId();

        ExecutorService executor =
            Executors.newFixedThreadPool(2);

        CountDownLatch depart = new CountDownLatch(1);

        Callable<Boolean> approbation = () -> {

            depart.await();

            try {

                rechargeService.approuverRecharge(
                    demandeId,
                    adminIdentifiant
                );

                return true;

            } catch (IllegalStateException e) {

                return false;
            }
        };

        try {

            Future<Boolean> premier =
                executor.submit(approbation);

            Future<Boolean> deuxieme =
                executor.submit(approbation);

            depart.countDown();

            boolean resultat1 =
                premier.get(15, TimeUnit.SECONDS);

            boolean resultat2 =
                deuxieme.get(15, TimeUnit.SECONDS);

            // Une seule approbation doit réussir.
            assertNotEquals(resultat1, resultat2);

            verifierSolde(Currency.XAF, "50000");

        } finally {

            executor.shutdownNow();
        }
    }


    // Vérifie les montants inférieurs aux seuils autorisés.
    @Test
    void testMontantsMinimumsRefuses() {

        for (Currency devise : Currency.values()) {

            BigDecimal montant = devise == Currency.XAF
                ? new BigDecimal("99")
                : new BigDecimal("0.99");

            assertThrows(
                IllegalArgumentException.class,
                () -> rechargeService.demanderRecharge(
                    clientIdentifiant, devise, montant
                )
            );
        }

        assertTrue(
            rechargeService.consulterMesDemandes(
                clientIdentifiant
            ).isEmpty()
        );
    }

    // Vérifie que les montants minimums sont acceptés.
    @Test
    void testMontantsMinimumsAcceptes() {

        for (Currency devise : Currency.values()) {

            BigDecimal montant = devise == Currency.XAF
                ? new BigDecimal("100")
                : BigDecimal.ONE;

            RechargeRequest demande =
                rechargeService.demanderRecharge(
                    clientIdentifiant, devise, montant
                );

            assertEquals(
                RechargeStatus.EN_ATTENTE,
                demande.getStatus()
            );
        }

        assertEquals(3,
            rechargeService.consulterMesDemandes(
                clientIdentifiant
            ).size()
        );
    }

    // Empêche plusieurs demandes en attente
    // pour un même portefeuille.
    @Test
    void testDoubleDemandeEnAttente() {

        creerDemande();

        assertThrows(
            IllegalStateException.class,
            () -> creerDemande()
        );

        assertEquals(1,
            rechargeService.consulterMesDemandes(
                clientIdentifiant
            ).size()
        );

        verifierSolde(Currency.XAF, "0");
    }

    // Autorise une nouvelle demande après traitement.
    @Test
    void testNouvelleDemandeApresTraitement() {

        RechargeRequest premiere = creerDemande();

        rechargeService.approuverRecharge(
            premiere.getId(),
            adminIdentifiant
        );

        RechargeRequest deuxieme = creerDemande();

        rechargeService.refuserRecharge(
            deuxieme.getId(),
            adminIdentifiant
        );

        RechargeRequest troisieme = creerDemande();

        assertEquals(
            RechargeStatus.EN_ATTENTE,
            troisieme.getStatus()
        );

        verifierSolde(Currency.XAF, "50000");
    }

    // Vérifie la protection contre deux demandes simultanées.
    @Test
    void testDemandesSimultanees() throws Exception {

        ExecutorService executor =
            Executors.newFixedThreadPool(2);

        CountDownLatch depart = new CountDownLatch(1);

        Callable<Boolean> operation = () -> {

            depart.await();

            try {
                creerDemande();
                return true;

            } catch (IllegalStateException e) {
                return false;
            }
        };

        try {

            Future<Boolean> premier =
                executor.submit(operation);

            Future<Boolean> second =
                executor.submit(operation);

            depart.countDown();

            boolean resultat1 =
                premier.get(15, TimeUnit.SECONDS);

            boolean resultat2 =
                second.get(15, TimeUnit.SECONDS);

            // Une seule demande doit réussir.
            assertNotEquals(resultat1, resultat2);

            assertEquals(1,
                rechargeService.consulterMesDemandes(
                    clientIdentifiant
                ).size()
            );

            verifierSolde(Currency.XAF, "0");

        } finally {
            executor.shutdownNow();
        }
    }

}