
package com.scrumteam.ewallet;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Tableau de bord administrateur et synthèse des comptes. */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Tableau de bord administrateur avec interface Thymeleaf.
     */
    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {

        User admin = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Administrateur introuvable"));

        List<User> utilisateurs = userService.getTousLesUtilisateurs();

        long clients = utilisateurs.stream()
                .filter(user -> user.getRole() == Role.CLIENT).count();

        long marchands = utilisateurs.stream()
                .filter(user -> user.getRole() == Role.MERCHANT).count();

        long admins = utilisateurs.stream()
                .filter(user -> user.getRole() == Role.ADMIN).count();

        long actifs = utilisateurs.stream()
                .filter(user -> user.getStatus() == UserStatus.ACTIVE).count();

        long inactifs = utilisateurs.stream()
                .filter(user -> user.getStatus() == UserStatus.INACTIVE).count();

        model.addAttribute("nomComplet", admin.getFullName());
        model.addAttribute("utilisateurs", utilisateurs);
        model.addAttribute("totalUtilisateurs", utilisateurs.size());
        model.addAttribute("nombreClients", clients);
        model.addAttribute("nombreMarchands", marchands);
        model.addAttribute("nombreAdmins", admins);
        model.addAttribute("nombreActifs", actifs);
        model.addAttribute("nombreInactifs", inactifs);

        return "admin/dashboard";
    }

    /**
     * API JSON conservée pour les autres modules du backend.
     */
    @GetMapping("/api/dashboard")
    @ResponseBody
    public Map<String, Object> dashboardApi(Principal principal) {

        User admin = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Administrateur introuvable"));

        List<User> utilisateurs = userService.getTousLesUtilisateurs();

        long clients = utilisateurs.stream()
                .filter(user -> user.getRole() == Role.CLIENT).count();

        long marchands = utilisateurs.stream()
                .filter(user -> user.getRole() == Role.MERCHANT).count();

        long admins = utilisateurs.stream()
                .filter(user -> user.getRole() == Role.ADMIN).count();

        long actifs = utilisateurs.stream()
                .filter(user -> user.getStatus() == UserStatus.ACTIVE).count();

        long inactifs = utilisateurs.stream()
                .filter(user -> user.getStatus() == UserStatus.INACTIVE).count();

        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message",
                "Bienvenue dans votre espace administrateur");
        resultat.put("fullName", admin.getFullName());
        resultat.put("role", admin.getRole());
        resultat.put("totalUtilisateurs", utilisateurs.size());
        resultat.put("nombreClients", clients);
        resultat.put("nombreMarchands", marchands);
        resultat.put("nombreAdmins", admins);
        resultat.put("nombreActifs", actifs);
        resultat.put("nombreInactifs", inactifs);

        return resultat;
    }
}
