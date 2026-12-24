package com.scrumteam.ewallet;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * Contrôleur responsable de l'espace administrateur.
 *
 * Il permet de consulter les premières statistiques
 * concernant les utilisateurs de l'application.
 */
@RestController
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;

    /**
     * Injection du service de gestion des utilisateurs.
     */
    public AdminController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Retourne les statistiques du tableau de bord
     * de l'administrateur.
     *
     * @param principal Administrateur actuellement connecté.
     * @return Les informations et statistiques du système.
     */
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Principal principal) {

        // Recherche de l'administrateur connecté.
        User admin = userService
            .rechercherParIdentifiant(principal.getName())
            .orElseThrow(() -> new IllegalArgumentException(
                "Administrateur introuvable"
            ));

        // Récupération de tous les utilisateurs.
        List<User> utilisateurs =
            userService.getTousLesUtilisateurs();

        // Compteurs des différents types d'utilisateurs.
        int nombreClients = 0;
        int nombreMarchands = 0;
        int nombreAdmins = 0;
        int nombreActifs = 0;
        int nombreInactifs = 0;

        // Parcours des utilisateurs pour calculer les statistiques.
        for (User user : utilisateurs) {

            if (user.getRole() == Role.CLIENT) {
                nombreClients++;
            }

            if (user.getRole() == Role.MERCHANT) {
                nombreMarchands++;
            }

            if (user.getRole() == Role.ADMIN) {
                nombreAdmins++;
            }

            if (user.getStatus() == UserStatus.ACTIVE) {
                nombreActifs++;
            }

            if (user.getStatus() == UserStatus.INACTIVE) {
                nombreInactifs++;
            }
        }

        // Préparation de la réponse du tableau de bord.
        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message", "Bienvenue dans votre espace administrateur");
        resultat.put("fullName", admin.getFullName());
        resultat.put("role", admin.getRole());

        resultat.put("totalUtilisateurs", utilisateurs.size());
        resultat.put("nombreClients", nombreClients);
        resultat.put("nombreMarchands", nombreMarchands);
        resultat.put("nombreAdmins", nombreAdmins);
        resultat.put("nombreActifs", nombreActifs);
        resultat.put("nombreInactifs", nombreInactifs);

        return resultat;
    }
}