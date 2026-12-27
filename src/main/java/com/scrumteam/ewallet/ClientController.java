package com.scrumteam.ewallet;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Espace web du client connecté. */
@Controller
@RequestMapping("/client")
public class ClientController {

    private final UserService userService;
    private final WalletService walletService;

    public ClientController(UserService userService,
                            WalletService walletService) {
        this.userService = userService;
        this.walletService = walletService;
    }

    /**
     * Tableau de bord client.
     */
    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {

        User user = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable"));

        model.addAttribute("nomComplet", user.getFullName());
        model.addAttribute("soldes",
                walletService.getSoldes(user.getId()));

        return "client/dashboard";
    }

    /**
     * Affichage de la page de transfert.
     * Les taux et frais sont provisoires pour le test frontend.
     */
    @GetMapping("/transfert")
    public String afficherTransfert(Principal principal, Model model) {

        User user = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable"));

        Map<Currency, BigDecimal> soldesOriginaux =
                walletService.getSoldes(user.getId());

        Map<String, BigDecimal> soldes = new LinkedHashMap<>();

        for (Currency devise : Currency.values()) {
            soldes.put(
                    devise.name(),
                    soldesOriginaux.getOrDefault(devise, BigDecimal.ZERO)
            );
        }

        Map<String, BigDecimal> taux = new LinkedHashMap<>();
        taux.put("USD", new BigDecimal("600"));
        taux.put("EUR", new BigDecimal("650"));

        model.addAttribute("soldes", soldes);
        model.addAttribute("taux", taux);
        model.addAttribute("pctFrais", new BigDecimal("2.5"));
        model.addAttribute("fraisFixeXaf", new BigDecimal("100"));
        model.addAttribute("pctTaxe", new BigDecimal("19.25"));

        return "client/transfert";
    }

    /**
     * Affichage du reçu sans transaction réelle.
     */
    @GetMapping({"/recu", "/recu/{id}"})
    public String afficherRecu(Model model) {

        model.addAttribute("transaction", null);

        return "client/recu";
    }

    /**
     * API JSON du tableau de bord conservée.
     */
        /**
     * Affichage de la page historique des transactions.
     * Les données sont fictives pour la maquette frontend.
     */
    @GetMapping("/historique")
    public String afficherHistorique() {
        return "client/historique";
    }
    /**
 * Affichage du détail d'une transaction fictive.
 * Données utilisées uniquement pour la maquette frontend.
 */
@GetMapping("/historique/{id}")
public String afficherDetailHistorique(
        @org.springframework.web.bind.annotation.PathVariable Long id,
        Model model) {

    model.addAttribute("idTransaction", id);

    return "client/historique-detail";
}
    @GetMapping("/api/dashboard")
    @ResponseBody
    public Map<String, Object> dashboardApi(Principal principal) {

        User user = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable"));

        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message", "Bienvenue dans votre espace client");
        resultat.put("id", user.getId());
        resultat.put("fullName", user.getFullName());
        resultat.put("role", user.getRole());
        resultat.put("soldes",
                walletService.getSoldes(user.getId()));

        return resultat;
    }
}
