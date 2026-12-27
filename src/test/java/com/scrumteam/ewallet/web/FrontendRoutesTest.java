package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Role;
import com.scrumteam.ewallet.User;
import com.scrumteam.ewallet.UserService;
import com.scrumteam.ewallet.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Routes préparées pour l'intégration : affichage, droits d'accès et envois non raccordés. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FrontendRoutesTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserService userService;

    @Autowired
    private WalletService walletService;

    @BeforeEach
    void creerClient() {
        userService.creerUtilisateur("Client Routes", "client-routes", "Test@2026", Role.CLIENT);
        userService.creerUtilisateur("Destinataire Routes", "destinataire-routes", "Test@2026", Role.CLIENT);
    }

    @ParameterizedTest
    @CsvSource({
            "CLIENT, /client/transfert, client/transfert",
            "CLIENT, /client/historique, client/historique",
            "CLIENT, /client/recu/1, client/recu",
            "MERCHANT, /merchant/paiements, merchant/paiements",
            "ADMIN, /admin/taux, admin/taux",
            "ADMIN, /admin/rapports?periode=mois&date=2026-12-27, admin/rapports"
    })
    void chaquePageSAfficheSeulementPourSonRole(String role, String url, String vue) throws Exception {
        mvc.perform(get(url).with(user("client-routes").roles(role)))
                .andExpect(status().isOk())
                .andExpect(view().name(vue));

        String autreRole = role.equals("ADMIN") ? "CLIENT" : "ADMIN";
        mvc.perform(get(url).with(user("client-routes").roles(autreRole)))
                .andExpect(status().isForbidden());
    }

    @Test
    void laPageDAccueilEstPublique() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));
        mvc.perform(get("/").with(user("client-routes").roles("CLIENT")))
                .andExpect(redirectedUrl("/client/dashboard"));
    }

    @Test
    void lesRessourcesPubliquesSontAccessibles() throws Exception {
        for (String url : new String[]{"/css/app.css", "/css/site.css", "/js/theme.js", "/js/calcul.js",
                "/css/fonts/manrope-latin-wght-normal.woff2"}) {
            mvc.perform(get(url)).andExpect(status().isOk());
        }
    }

    @Test
    void unRecuInconnuRenvoie404() throws Exception {
        mvc.perform(get("/client/recu/999").with(user("client-routes").roles("CLIENT")))
                .andExpect(status().isNotFound());
    }

    @Test
    void unEnvoiValideAfficheLeStatutEnvoyeSansToucherAuSolde() throws Exception {
        User client = userService.rechercherParIdentifiant("client-routes").orElseThrow();
        var avant = walletService.getSoldes(client.getId());

        MvcResult envoi = mvc.perform(envoyer("destinataire-routes", "10000"))
                .andExpect(redirectedUrl("/client/transfert"))
                .andExpect(flash().attribute("envoye", true))
                .andReturn();
        mvc.perform(get("/client/transfert").flashAttrs(envoi.getFlashMap())
                        .with(user("client-routes").roles("CLIENT")))
                .andExpect(content().string(containsString("Démonstration")))
                .andExpect(content().string(containsString("data-envoye=\"true\"")));

        assertEquals(avant, walletService.getSoldes(client.getId()));
    }

    @ParameterizedTest
    @CsvSource({
            "inconnu-routes, 10000, Aucun compte",
            "client-routes, 10000, vous-même",
            "destinataire-routes, 0, supérieur à zéro",
            "destinataire-routes, abc, supérieur à zéro"
    })
    void unEnvoiInvalideConserveLaSaisie(String destinataire, String montant, String message) throws Exception {
        mvc.perform(envoyer(destinataire, montant))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(message)))
                .andExpect(content().string(containsString("value=\"" + destinataire + "\"")));
    }

    private MockHttpServletRequestBuilder envoyer(String destinataire, String montant) {
        return post("/client/transfert").with(csrf())
                .with(user("client-routes").roles("CLIENT"))
                .param("destinataire", destinataire)
                .param("deviseSource", "XAF").param("deviseCible", "USD")
                .param("montant", montant);
    }

    @ParameterizedTest
    @CsvSource({"CLIENT, CLIENT", "MERCHANT, MERCHANT", ", CLIENT"})
    void lInscriptionCreeLeTypeDeCompteChoisi(String typeCompte, Role attendu) throws Exception {
        MockHttpServletRequestBuilder requete = inscrire();
        if (typeCompte != null) requete.param("typeCompte", typeCompte);
        mvc.perform(requete).andExpect(redirectedUrl("/login?registered"));
        assertEquals(attendu, userService.rechercherParIdentifiant("nouveau-routes").orElseThrow().getRole());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "admin", "AUTRE"})
    void lInscriptionRefuseToutAutreType(String typeCompte) throws Exception {
        mvc.perform(inscrire().param("typeCompte", typeCompte)).andExpect(view().name("inscription"));
        assertFalse(userService.identifiantExiste("nouveau-routes"));
    }

    private MockHttpServletRequestBuilder inscrire() {
        return post("/inscription").with(csrf())
                .param("fullName", "Nouveau Compte").param("emailOrUsername", "nouveau-routes")
                .param("password", "Test@2026");
    }

    @Test
    void leTauxNonRaccordeEstSignale() throws Exception {
        mvc.perform(post("/admin/taux").with(csrf()).with(user("admin").roles("ADMIN"))
                        .param("deviseSource", "USD").param("deviseCible", "XAF")
                        .param("taux", "600").param("dateEffet", "2026-12-27T08:00"))
                .andExpect(redirectedUrl("/admin/taux"))
                .andExpect(flash().attributeExists("error"));
    }
}
