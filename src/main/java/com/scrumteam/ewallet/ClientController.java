package com.scrumteam.ewallet;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * Contrôleur responsable de l'espace client.
 *
 * Seuls les utilisateurs ayant le rôle CLIENT
 * peuvent accéder aux routes de ce contrôleur.
 */
@RestController
@RequestMapping("/client")
public class ClientController {

    private final UserService userService;
    private final WalletService walletService;

    /**
     * Injection des services nécessaires au contrôleur.
     */
    public ClientController(UserService userService,
                            WalletService walletService) {

        this.userService = userService;
        this.walletService = walletService;
    }

    /**
     * Retourne les informations du tableau de bord
     * du client actuellement connecté.
     *
     * @param principal Informations sur l'utilisateur connecté.
     * @return Les informations du client et ses soldes.
     */
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Principal principal) {

        // Récupération de l'identifiant de l'utilisateur connecté.
        String identifiant = principal.getName();

        // Recherche du client dans la base de données.
        User user = userService
            .rechercherParIdentifiant(identifiant)
            .orElseThrow(() -> new IllegalArgumentException(
                "Utilisateur introuvable"
            ));

        // Préparation des informations à retourner.
        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message", "Bienvenue dans votre espace client");
        resultat.put("id", user.getId());
        resultat.put("fullName", user.getFullName());
        resultat.put("role", user.getRole());

        // Récupération des soldes dans les différentes devises.
        resultat.put("soldes",
            walletService.getSoldes(user.getId()));

        return resultat;
    }
}