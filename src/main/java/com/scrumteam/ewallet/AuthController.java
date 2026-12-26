package com.scrumteam.ewallet;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Pages publiques et inscription des nouveaux clients. */
@Controller
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/")
    public String accueil() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/inscription")
    public String inscription() {
        return "inscription";
    }

    @PostMapping("/inscription")
    public String creerCompte(
            @RequestParam String fullName,
            @RequestParam String emailOrUsername,
            @RequestParam String password,
            Model model) {

        String nom = fullName == null ? "" : fullName.trim();
        String identifiant = emailOrUsername == null ? "" : emailOrUsername.trim();

        if (nom.isBlank() || identifiant.isBlank()
                || password == null || password.length() < 6) {
            model.addAttribute("erreur",
                    "Veuillez remplir tous les champs. Le mot de passe doit contenir au moins 6 caractères.");
            model.addAttribute("fullName", nom);
            model.addAttribute("emailOrUsername", identifiant);
            return "inscription";
        }

        if (userService.identifiantExiste(identifiant)) {
            model.addAttribute("erreur", "Cet email ou identifiant est déjà utilisé.");
            model.addAttribute("fullName", nom);
            model.addAttribute("emailOrUsername", identifiant);
            return "inscription";
        }

        try {
            // Le rôle est fixé côté serveur : aucun visiteur ne peut s'inscrire ADMIN/MERCHANT.
            userService.creerUtilisateur(nom, identifiant, password, Role.CLIENT);
        } catch (IllegalArgumentException exception) {
            model.addAttribute("erreur", exception.getMessage());
            model.addAttribute("fullName", nom);
            model.addAttribute("emailOrUsername", identifiant);
            return "inscription";
        }

        return "redirect:/login?registered";
    }
}
