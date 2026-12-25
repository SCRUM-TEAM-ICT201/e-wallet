package com.scrumteam.ewallet;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.util.List;

/** Tableau de bord administrateur et synthèse des comptes. */
@Controller
@RequestMapping("/admin")
public class AdminController {
    private final UserService userService;

    public AdminController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        User admin = userService.rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("Administrateur introuvable"));
        List<User> utilisateurs = userService.getTousLesUtilisateurs();

        long clients = utilisateurs.stream().filter(user -> user.getRole() == Role.CLIENT).count();
        long marchands = utilisateurs.stream().filter(user -> user.getRole() == Role.MERCHANT).count();
        long admins = utilisateurs.stream().filter(user -> user.getRole() == Role.ADMIN).count();
        long actifs = utilisateurs.stream().filter(user -> user.getStatus() == UserStatus.ACTIVE).count();
        long inactifs = utilisateurs.stream().filter(user -> user.getStatus() == UserStatus.INACTIVE).count();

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
}
