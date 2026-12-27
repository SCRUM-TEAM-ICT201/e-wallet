
package com.scrumteam.ewallet;

import com.scrumteam.ewallet.web.SampleData;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Espace web du marchand connecté. */
@Controller
@RequestMapping("/merchant")
public class MerchantController {

    private final UserService userService;
    private final WalletService walletService;

    public MerchantController(UserService userService,
                              WalletService walletService) {
        this.userService = userService;
        this.walletService = walletService;
    }

    /**
     * Tableau de bord marchand avec interface Thymeleaf.
     */
    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {

        User user = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Marchand introuvable"));

        model.addAttribute("nomComplet", user.getFullName());
        model.addAttribute("soldes",
                walletService.getSoldes(user.getId()));

        // TODO backend : derniers paiements reçus par le marchand connecté.
        model.addAttribute("paiements", SampleData.merchantPayments());

        return "merchant/dashboard";
    }

    /** Paiements reçus et commissions (FR-08). */
    @GetMapping("/paiements")
    public String afficherPaiements(Model model) {
        // TODO backend : paiements reçus par le marchand connecté.
        model.addAttribute("paiements", SampleData.merchantPayments());
        return "merchant/paiements";
    }

    /**
     * API JSON conservée pour les autres modules backend.
     */
    @GetMapping("/api/dashboard")
    @ResponseBody
    public Map<String, Object> dashboardApi(Principal principal) {

        User user = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Marchand introuvable"));

        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message",
                "Bienvenue dans votre espace marchand");
        resultat.put("id", user.getId());
        resultat.put("fullName", user.getFullName());
        resultat.put("role", user.getRole());
        resultat.put("soldes",
                walletService.getSoldes(user.getId()));

        return resultat;
    }
}
