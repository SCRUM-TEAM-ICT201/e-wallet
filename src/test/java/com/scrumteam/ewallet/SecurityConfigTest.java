package com.scrumteam.ewallet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.security.test.web.servlet.setup
    .SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.security.test.web.servlet.request
    .SecurityMockMvcRequestBuilders.formLogin;

import static org.springframework.security.test.web.servlet.request
    .SecurityMockMvcRequestPostProcessors.csrf;

import static org.springframework.test.web.servlet.request
    .MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet.result
    .MockMvcResultMatchers.*;

import static org.springframework.security.test.web.servlet.response
    .SecurityMockMvcResultMatchers.*;

/**
 * Tests d'intégration de la configuration de sécurité.
 *
 * Vérifie les accès HTTP, les rôles, les redirections,
 * les sessions et la protection CSRF.
 */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:ewallet_security_test",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@ActiveProfiles("test")
@Transactional
class SecurityConfigTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserService userService;

    private MockMvc mockMvc;

    /**
     * Prépare MockMvc et les comptes de test
     * avant l'exécution de chaque test.
     */
    @BeforeEach
    void initialiser() {

        // Activation des véritables filtres Spring Security.
        mockMvc = MockMvcBuilders
            .webAppContextSetup(context)
            .apply(springSecurity())
            .build();

        // Création des utilisateurs dans la base temporaire.
        userService.creerUtilisateur(
            "Client Test",
            "clientsec",
            "Test@2026",
            Role.CLIENT
        );

        userService.creerUtilisateur(
            "Marchand Test",
            "marchandsec",
            "Test@2026",
            Role.MERCHANT
        );

        userService.creerUtilisateur(
            "Admin Test",
            "adminsec",
            "Test@2026",
            Role.ADMIN
        );
    }

    /**
     * Connecte un utilisateur et récupère sa session.
     *
     * Cette méthode évite de répéter les instructions
     * de connexion dans chaque test.
     */
    private MockHttpSession connecter(
            String identifiant) throws Exception {

        return (MockHttpSession) mockMvc.perform(
            formLogin()
                .user(identifiant)
                .password("Test@2026")
        )
        .andExpect(authenticated())
        .andReturn()
        .getRequest()
        .getSession(false);
    }

    /**
     * Vérifie que la page de connexion est publique.
     */
    @Test
    void testPageConnexionAccessible() throws Exception {

        mockMvc.perform(get("/login"))
            .andExpect(status().isOk());
    }

    /**
     * Vérifie qu'un visiteur non connecté
     * est redirigé vers la page de connexion.
     */
    @Test
    void testAccesSansConnexion() throws Exception {

        mockMvc.perform(get("/client/dashboard"))
            .andExpect(status().is3xxRedirection())
            .andExpect(
                redirectedUrl("/login")
            );
    }

    /**
     * Vérifie la redirection du client après connexion.
     */
    @Test
    void testRedirectionClient() throws Exception {

        mockMvc.perform(
            formLogin()
                .user("clientsec")
                .password("Test@2026")
        )
        .andExpect(authenticated())
        .andExpect(
            redirectedUrl("/client/dashboard")
        );
    }

    /**
     * Vérifie la redirection du marchand.
     */
    @Test
    void testRedirectionMarchand() throws Exception {

        mockMvc.perform(
            formLogin()
                .user("marchandsec")
                .password("Test@2026")
        )
        .andExpect(authenticated())
        .andExpect(
            redirectedUrl("/merchant/dashboard")
        );
    }

    /**
     * Vérifie la redirection de l'administrateur.
     */
    @Test
    void testRedirectionAdmin() throws Exception {

        mockMvc.perform(
            formLogin()
                .user("adminsec")
                .password("Test@2026")
        )
        .andExpect(authenticated())
        .andExpect(
            redirectedUrl("/admin/dashboard")
        );
    }

    /**
     * Vérifie les autorisations du client.
     */
    @Test
    void testAutorisationsClient() throws Exception {

        MockHttpSession session = connecter("clientsec");

        // Le client peut accéder à son espace.
        mockMvc.perform(
            get("/client/dashboard").session(session)
        )
        .andExpect(status().isOk());

        // Les autres espaces lui sont interdits.
        mockMvc.perform(
            get("/merchant/dashboard").session(session)
        )
        .andExpect(status().isForbidden());

        mockMvc.perform(
            get("/admin/dashboard").session(session)
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Vérifie les autorisations du marchand.
     */
    @Test
    void testAutorisationsMarchand() throws Exception {

        MockHttpSession session = connecter("marchandsec");

        mockMvc.perform(
            get("/merchant/dashboard").session(session)
        )
        .andExpect(status().isOk());

        mockMvc.perform(
            get("/client/dashboard").session(session)
        )
        .andExpect(status().isForbidden());

        mockMvc.perform(
            get("/admin/dashboard").session(session)
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Vérifie les autorisations de l'administrateur.
     */
    @Test
    void testAutorisationsAdmin() throws Exception {

        MockHttpSession session = connecter("adminsec");

        mockMvc.perform(
            get("/admin/dashboard").session(session)
        )
        .andExpect(status().isOk());

        mockMvc.perform(
            get("/client/dashboard").session(session)
        )
        .andExpect(status().isForbidden());

        mockMvc.perform(
            get("/merchant/dashboard").session(session)
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Vérifie le refus d'un mauvais mot de passe
     * depuis le formulaire de connexion.
     */
    @Test
    void testEchecConnexion() throws Exception {

        mockMvc.perform(
            formLogin()
                .user("clientsec")
                .password("MauvaisMotDePasse")
        )
        .andExpect(unauthenticated())
        .andExpect(redirectedUrl("/login?error"));
    }

    /**
     * Vérifie la destruction de la session
     * lors de la déconnexion.
     */
    @Test
    void testDeconnexion() throws Exception {

        MockHttpSession session = connecter("clientsec");

        assertNotNull(session);

        mockMvc.perform(
            post("/logout")
                .session(session)
                .with(csrf())
        )
        .andExpect(unauthenticated())
        .andExpect(redirectedUrl("/login?logout"));

        // La session précédente doit être invalidée.
        assertTrue(session.isInvalid());

        // Sans session, le tableau de bord est inaccessible.
        mockMvc.perform(get("/client/dashboard"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login"));
    }

    /**
     * Vérifie que la déconnexion sans jeton CSRF
     * est refusée.
     */
    @Test
    void testProtectionCsrf() throws Exception {

        MockHttpSession session = connecter("clientsec");

        mockMvc.perform(
            post("/logout").session(session)
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Vérifie que même un administrateur
     * ne peut pas accéder à la console H2.
     */
    @Test
    void testProtectionConsoleH2() throws Exception {

        MockHttpSession session = connecter("adminsec");

        mockMvc.perform(
            get("/h2-console/").session(session)
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Un client ne peut pas accéder aux demandes globales.
     */
    @Test
    void testClientAccesRechargesAdmin() throws Exception {

        MockHttpSession session = connecter("clientsec");

        mockMvc.perform(
            get("/admin/recharges").session(session)
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Un client ne peut pas approuver une recharge.
     */
    @Test
    void testClientApprobationInterdite() throws Exception {

        MockHttpSession session = connecter("clientsec");

        mockMvc.perform(
            post("/admin/recharges/1/approuver")
                .session(session)
                .with(csrf())
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Un marchand ne peut pas demander de recharge.
     */
    @Test
    void testMarchandRechargeInterdite() throws Exception {

        MockHttpSession session = connecter("marchandsec");

        mockMvc.perform(
            post("/client/recharges")
                .session(session)
                .with(csrf())
                .param("currency", "XAF")
                .param("amount", "50000")
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Une demande sans jeton CSRF doit être refusée.
     */
    @Test
    void testRechargeSansCsrf() throws Exception {

        MockHttpSession session = connecter("clientsec");

        mockMvc.perform(
            post("/client/recharges")
                .session(session)
                .param("currency", "XAF")
                .param("amount", "50000")
        )
        .andExpect(status().isForbidden());
    }

    /**
     * Un client authentifié peut soumettre une demande.
     */
    @Test
    void testSoumissionRechargeAutorisee() throws Exception {

        MockHttpSession session = connecter("clientsec");

        mockMvc.perform(
            post("/client/recharges")
                .session(session)
                .with(csrf())
                .param("currency", "XAF")
                .param("amount", "50000")
        )
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/client/recharges"))
        .andExpect(flash().attributeExists("success"));
    }
}