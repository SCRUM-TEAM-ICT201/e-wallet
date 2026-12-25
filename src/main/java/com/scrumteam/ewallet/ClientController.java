
package com.scrumteam.ewallet;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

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
     * Tableau de bord client avec interface Thymeleaf.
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
     * API JSON conservée pour les autres modules backend.
     */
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
