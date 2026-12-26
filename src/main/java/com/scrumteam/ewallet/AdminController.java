package com.scrumteam.ewallet;

import java.security.Principal;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import com.scrumteam.ewallet.service.AdminDashboardService;

/**
 * Tableau de bord administrateur et synthèse des comptes.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final AdminDashboardService dashboardService;

    public AdminController(
            UserService userService,
            AdminDashboardService dashboardService) {

        this.userService = userService;
        this.dashboardService = dashboardService;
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

        Map<String, Object> statistiques =
                dashboardService.obtenirStatistiques();

        model.addAttribute("nomComplet", admin.getFullName());
        model.addAllAttributes(statistiques);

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

        Map<String, Object> resultat =
                new LinkedHashMap<>(
                        dashboardService.obtenirStatistiques()
                );

        resultat.put("message",
                "Bienvenue dans votre espace administrateur");

        resultat.put("fullName", admin.getFullName());
        resultat.put("role", admin.getRole());

        return resultat;
    }
}