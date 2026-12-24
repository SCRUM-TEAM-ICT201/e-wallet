package com.scrumteam.ewallet;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * Contrôleur responsable de l'espace marchand.
 *
 * Les routes sont réservées aux utilisateurs
 * possédant le rôle MERCHANT.
 */
@RestController
@RequestMapping("/merchant")
public class MerchantController {

    private final UserService userService;
    private final WalletService walletService;

    /**
     * Injection des services par le constructeur.
     */
    public MerchantController(UserService userService,
                              WalletService walletService) {

        this.userService = userService;
        this.walletService = walletService;
    }

    /**
     * Retourne les informations du marchand connecté
     * ainsi que les soldes de ses portefeuilles.
     *
     * @param principal Utilisateur actuellement connecté.
     * @return Les données du tableau de bord marchand.
     */
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Principal principal) {

        // Recherche du marchand actuellement connecté.
        User user = userService
            .rechercherParIdentifiant(principal.getName())
            .orElseThrow(() -> new IllegalArgumentException(
                "Marchand introuvable"
            ));

        // Préparation des données du tableau de bord.
        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message", "Bienvenue dans votre espace marchand");
        resultat.put("id", user.getId());
        resultat.put("fullName", user.getFullName());
        resultat.put("role", user.getRole());

        // Consultation des soldes du marchand.
        resultat.put("soldes",
            walletService.getSoldes(user.getId()));

        return resultat;
    }
}