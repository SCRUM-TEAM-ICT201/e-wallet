package com.scrumteam.ewallet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests d'intégration du service de gestion des utilisateurs.
 *
 * Une base H2 en mémoire est utilisée pour protéger
 * les données réelles de notre application.
 */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:ewallet_test",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Transactional
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * Vérifie la création et l'enregistrement d'un utilisateur.
     */
    @Test
    void testCreationUtilisateur() {

        User user = userService.creerUtilisateur(
            "Client Test",
            "clienttest",
            "Test@2026",
            Role.CLIENT
        );

        assertNotNull(user.getId());
        assertEquals("Client Test", user.getFullName());
        assertEquals(Role.CLIENT, user.getRole());
        assertEquals(UserStatus.ACTIVE, user.getStatus());
    }

    /**
     * Vérifie que le mot de passe est correctement haché.
     */
    @Test
    void testHachageMotDePasse() {

        String password = "Test@2026";

        User user = userService.creerUtilisateur(
            "Client Test",
            "testpassword",
            password,
            Role.CLIENT
        );

        // Le mot de passe ne doit pas être stocké en clair.
        assertNotEquals(password, user.getPasswordHash());

        // BCrypt doit reconnaître le mot de passe original.
        assertTrue(passwordEncoder.matches(
            password,
            user.getPasswordHash()
        ));

        // Un mauvais mot de passe doit être refusé.
        assertFalse(passwordEncoder.matches(
            "MauvaisMotDePasse",
            user.getPasswordHash()
        ));
    }

    /**
     * Vérifie la création automatique des trois portefeuilles.
     */
    @Test
    void testCreationPortefeuilles() {

        User user = userService.creerUtilisateur(
            "Client Test",
            "testwallet",
            "Test@2026",
            Role.CLIENT
        );

        assertEquals(
            3,
            walletService.getPortefeuilles(user.getId()).size()
        );
    }

    /**
     * Vérifie que les trois devises sont disponibles
     * et que leurs soldes sont initialisés à zéro.
     */
    @Test
    void testSoldesInitiaux() {

        User user = userService.creerUtilisateur(
            "Client Test",
            "testsolde",
            "Test@2026",
            Role.CLIENT
        );

        Map<Currency, BigDecimal> soldes =
            walletService.getSoldes(user.getId());

        assertEquals(3, soldes.size());

        for (Currency currency : Currency.values()) {

            assertTrue(soldes.containsKey(currency));

            assertEquals(
                0,
                soldes.get(currency).compareTo(BigDecimal.ZERO)
            );
        }
    }

    /**
     * Vérifie qu'un identifiant déjà utilisé est refusé.
     */
    @Test
    void testIdentifiantDuplique() {

        userService.creerUtilisateur(
            "Premier Client",
            "doublon",
            "Test@2026",
            Role.CLIENT
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> userService.creerUtilisateur(
                "Deuxieme Client",
                "doublon",
                "Test@2026",
                Role.CLIENT
            )
        );
    }

    /**
     * Vérifie la recherche d'un utilisateur existant.
     */
    @Test
    void testRechercheUtilisateur() {

        userService.creerUtilisateur(
            "Client Test",
            "recherchetest",
            "Test@2026",
            Role.CLIENT
        );

        assertTrue(
            userService.rechercherParIdentifiant(
                "recherchetest"
            ).isPresent()
        );
    }

    /**
     * Vérifie la recherche d'un utilisateur inexistant.
     */
    @Test
    void testUtilisateurInexistant() {

        assertTrue(
            userService.rechercherParIdentifiant(
                "utilisateur_inexistant"
            ).isEmpty()
        );
    }

    /**
     * Vérifie la méthode de contrôle d'existence
     * d'un identifiant.
     */
    @Test
    void testIdentifiantExiste() {

        userService.creerUtilisateur(
            "Client Test",
            "existencetest",
            "Test@2026",
            Role.CLIENT
        );

        assertTrue(
            userService.identifiantExiste("existencetest")
        );

        assertFalse(
            userService.identifiantExiste("inexistant")
        );
    }
}