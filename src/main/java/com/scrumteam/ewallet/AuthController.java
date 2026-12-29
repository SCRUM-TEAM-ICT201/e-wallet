package com.scrumteam.ewallet;

import com.scrumteam.ewallet.service.rate.ExchangeRateService;
import com.scrumteam.ewallet.service.transfer.TransferService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

/** Pages publiques et inscription des clients et des marchands. */
@Controller
public class AuthController {
    private final UserService userService;
    private final ExchangeRateService exchangeRateService;
    private final TransferService transferService;

    public AuthController(UserService userService,
                          ExchangeRateService exchangeRateService,
                          TransferService transferService) {
        this.userService = userService;
        this.exchangeRateService = exchangeRateService;
        this.transferService = transferService;
    }

    /** Page d'accueil publique ; un utilisateur connecté retrouve son espace. */
    @GetMapping("/")
    public String accueil(@ModelAttribute("role") String role, Model model) {
        return switch (role) {
            case "CLIENT" -> "redirect:/client/dashboard";
            case "MERCHANT" -> "redirect:/merchant/dashboard";
            case "ADMIN" -> "redirect:/admin/dashboard";
            default -> {
                model.addAttribute("taux", exchangeRateService.getRatesInXaf());
                model.addAttribute("tauxConversion",
                        exchangeRateService.getTauxConversion());
                model.addAttribute("pctFrais", new BigDecimal("2.5"));
                model.addAttribute("fraisFixeXaf", new BigDecimal("100"));
                model.addAttribute("pctTaxe", transferService.getTaxRatePercent());
                model.addAttribute("pctCommission", transferService.getCommissionRatePercent());
                yield "index";
            }
        };
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/inscription")
    public String inscription() {
        return "inscription";
    }

    /**
     * Inscription d'un client ou d'un marchand.
     * Le type de compte est comparé à une liste fermée : ADMIN n'est jamais accepté.
     */
    @PostMapping("/inscription")
    public String creerCompte(
            @RequestParam String fullName,
            @RequestParam String emailOrUsername,
            @RequestParam String password,
            @RequestParam(defaultValue = "CLIENT") String typeCompte,
            Model model,
            RedirectAttributes redirectAttributes) {

        String nom = fullName.trim();
        String identifiant = emailOrUsername.trim();
        Role role = switch (typeCompte) {
            case "CLIENT" -> Role.CLIENT;
            case "MERCHANT" -> Role.MERCHANT;
            default -> null;
        };

        String erreur = null;
        if (role == null) {
            erreur = "Choisissez un compte client ou un compte marchand.";
        } else if (nom.isBlank() || identifiant.isBlank() || password.length() < 6) {
            erreur = "Veuillez remplir tous les champs. Le mot de passe doit contenir au moins 6 caractères.";
        } else if (userService.identifiantExiste(identifiant)) {
            erreur = "Cet email ou identifiant est déjà utilisé.";
        } else {
            try {
                userService.creerUtilisateur(nom, identifiant, password, role);
            } catch (IllegalArgumentException exception) {
                erreur = exception.getMessage();
            }
        }

        if (erreur != null) {
            model.addAttribute("erreur", erreur);
            model.addAttribute("fullName", nom);
            model.addAttribute("emailOrUsername", identifiant);
            model.addAttribute("typeCompte", typeCompte);
            return "inscription";
        }

        redirectAttributes.addFlashAttribute("identifiant", identifiant);
        redirectAttributes.addFlashAttribute("compteMarchand", role == Role.MERCHANT);
        return "redirect:/login?registered";
    }
}
