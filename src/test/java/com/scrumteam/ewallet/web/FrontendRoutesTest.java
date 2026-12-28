package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.Role;
import com.scrumteam.ewallet.User;
import com.scrumteam.ewallet.UserService;
import com.scrumteam.ewallet.Wallet;
import com.scrumteam.ewallet.WalletRepository;
import com.scrumteam.ewallet.WalletService;
import com.scrumteam.ewallet.service.transfer.TransferService;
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

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Tests d'intégration des routes web connectées au backend et à la base de données. */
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

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransferService transferService;

    private Long recuId;

    @BeforeEach
    void creerClient() {
        User client = userService.creerUtilisateur("Client Routes", "client-routes", "Test@2026", Role.CLIENT);
        userService.creerUtilisateur("Destinataire Routes", "destinataire-routes", "Test@2026", Role.CLIENT);

        Wallet w = walletRepository.findByUserIdAndCurrency(client.getId(), Currency.XAF).orElseThrow();
        w.setBalance(new BigDecimal("50000"));
        walletRepository.save(w);

        TransactionView tx = transferService.transferer(
                "client-routes", "destinataire-routes", Currency.XAF, Currency.USD, new BigDecimal("1000"));
        recuId = tx.id();
    }

    @ParameterizedTest
    @CsvSource({
            "CLIENT, /client/transfert, client/transfert",
            "CLIENT, /client/historique, client/historique",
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
    void leRecuAppartenantAuClientSAffiche() throws Exception {
        mvc.perform(get("/client/recu/" + recuId).with(user("client-routes").roles("CLIENT")))
                .andExpect(status().isOk())
                .andExpect(view().name("client/recu"));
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
        mvc.perform(get("/client/recu/999999").with(user("client-routes").roles("CLIENT")))
                .andExpect(status().isNotFound());
    }

    @Test
    void unEnvoiValideDebiteEtRedirigeVersLeRecu() throws Exception {
        User client = userService.rechercherParIdentifiant("client-routes").orElseThrow();
        BigDecimal soldeAvant = walletService.getSolde(client.getId(), Currency.XAF);

        MvcResult envoi = mvc.perform(envoyer("destinataire-routes", "10000"))
                .andExpect(redirectedUrlPattern("/client/recu/*"))
                .andReturn();

        String redirect = envoi.getResponse().getRedirectedUrl();
        mvc.perform(get(redirect).with(user("client-routes").roles("CLIENT")))
                .andExpect(status().isOk())
                .andExpect(view().name("client/recu"))
                .andExpect(content().string(containsString("10 417")));

        BigDecimal soldeApres = walletService.getSolde(client.getId(), Currency.XAF);
        assertEquals(0, soldeAvant.subtract(new BigDecimal("10417")).compareTo(soldeApres));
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
    void lAdminPeutEnregistrerUnNouveauTaux() throws Exception {
        mvc.perform(post("/admin/taux").with(csrf()).with(user("admin").roles("ADMIN"))
                        .param("deviseSource", "USD").param("deviseCible", "XAF")
                        .param("taux", "610").param("dateEffet", "2026-12-27T08:00"))
                .andExpect(redirectedUrl("/admin/taux"))
                .andExpect(flash().attributeExists("success"));
    }

    @Test
    void unTauxInvalideEstRejeteAvecErreur() throws Exception {
        mvc.perform(post("/admin/taux").with(csrf()).with(user("admin").roles("ADMIN"))
                        .param("deviseSource", "USD").param("deviseCible", "USD")
                        .param("taux", "1").param("dateEffet", "2026-12-27T08:00"))
                .andExpect(redirectedUrl("/admin/taux"))
                .andExpect(flash().attributeExists("error"));
    }
}
