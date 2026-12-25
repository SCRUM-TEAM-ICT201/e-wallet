package com.scrumteam.ewallet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests d'intégration du système d'authentification.
 *
 * Vérifie les identifiants, les mots de passe,
 * les rôles et le statut des utilisateurs.
 */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:ewallet_auth_test",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Transactional
class AuthenticationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomUserDetailsService customUserDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /**
     * Méthode utilitaire permettant de simuler
     * une demande d'authentification.
     */
    private Authentication authentifier(
            String identifiant, String password) {

        // Configuration du fournisseur d'authentification.
        DaoAuthenticationProvider provider =
            new DaoAuthenticationProvider(
                customUserDetailsService
            );

        // Utilisation de BCrypt pour vérifier le mot de passe.
        provider.setPasswordEncoder(passwordEncoder);

        // Création d'une demande d'authentification.
        return provider.authenticate(
            new UsernamePasswordAuthenticationToken(
                identifiant,
                password
            )
        );
    }

    /**
     * Vérifie qu'un client actif peut se connecter.
     */
    @Test
    void testConnexionClient() {

        userService.creerUtilisateur(
            "Client Test",
            "clientauth",
            "Test@2026",
            Role.CLIENT
        );

        Authentication authentication =
            authentifier("clientauth", "Test@2026");

        assertTrue(authentication.isAuthenticated());

        assertEquals(
            "clientauth",
            authentication.getName()
        );

        assertTrue(
            authentication.getAuthorities()
                .stream()
                .anyMatch(a ->
                    a.getAuthority().equals("ROLE_CLIENT")
                )
        );
    }

    /**
     * Vérifie la connexion et le rôle du marchand.
     */
    @Test
    void testConnexionMarchand() {

        userService.creerUtilisateur(
            "Marchand Test",
            "marchandauth",
            "Test@2026",
            Role.MERCHANT
        );

        Authentication authentication =
            authentifier("marchandauth", "Test@2026");

        assertTrue(authentication.isAuthenticated());

        assertTrue(
            authentication.getAuthorities()
                .stream()
                .anyMatch(a ->
                    a.getAuthority().equals("ROLE_MERCHANT")
                )
        );
    }

    /**
     * Vérifie la connexion et le rôle de l'administrateur.
     */
    @Test
    void testConnexionAdmin() {

        userService.creerUtilisateur(
            "Admin Test",
            "adminauth",
            "Test@2026",
            Role.ADMIN
        );

        Authentication authentication =
            authentifier("adminauth", "Test@2026");

        assertTrue(authentication.isAuthenticated());

        assertTrue(
            authentication.getAuthorities()
                .stream()
                .anyMatch(a ->
                    a.getAuthority().equals("ROLE_ADMIN")
                )
        );
    }

    /**
     * Vérifie qu'un mauvais mot de passe est refusé.
     */
    @Test
    void testMotDePasseIncorrect() {

        userService.creerUtilisateur(
            "Client Test",
            "passwordauth",
            "Test@2026",
            Role.CLIENT
        );

        assertThrows(
            BadCredentialsException.class,
            () -> authentifier(
                "passwordauth",
                "MauvaisMotDePasse"
            )
        );
    }

    /**
     * Vérifie qu'un utilisateur inexistant
     * ne peut pas se connecter.
     */
    @Test
    void testUtilisateurInexistant() {

        assertThrows(
            BadCredentialsException.class,
            () -> authentifier(
                "utilisateurinconnu",
                "Test@2026"
            )
        );
    }

    /**
     * Vérifie qu'un compte inactif ne peut pas
     * se connecter, même avec le bon mot de passe.
     */
    @Test
    void testCompteInactif() {

        User user = userService.creerUtilisateur(
            "Client Inactif",
            "inactifauth",
            "Test@2026",
            Role.CLIENT
        );

        // Désactivation du compte.
        user.setStatus(UserStatus.INACTIVE);

        userRepository.saveAndFlush(user);

        // La connexion doit être refusée.
        assertThrows(
            DisabledException.class,
            () -> authentifier(
                "inactifauth",
                "Test@2026"
            )
        );
    }
}