package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.exception.InvalidRateException;
import com.scrumteam.ewallet.service.rate.ExchangeRateService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;

/** Gestion des taux de change par l'administrateur (FR-02). */
@Controller
@RequestMapping("/admin/taux")
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;

    public ExchangeRateController(ExchangeRateService exchangeRateService) {
        this.exchangeRateService = exchangeRateService;
    }

    @GetMapping
    public String afficherTaux(Model model) {
        model.addAttribute("taux", exchangeRateService.getTousLesTaux());
        model.addAttribute("devises", Currency.values());
        return "admin/taux";
    }

    /** Création et mise à jour : un nouveau taux s'ajoute, les anciens sont conservés. */
    @PostMapping
    public String enregistrerTaux(
            @RequestParam Currency deviseSource,
            @RequestParam Currency deviseCible,
            @RequestParam BigDecimal taux,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateEffet,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            String auteur = principal != null ? principal.getName() : "admin";
            exchangeRateService.modifierTaux(deviseSource, deviseCible, taux, dateEffet, auteur);
            redirectAttributes.addFlashAttribute("success",
                    "Taux enregistré : 1 " + deviseSource + " = " + taux.stripTrailingZeros().toPlainString() + " " + deviseCible + ".");
        } catch (InvalidRateException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/admin/taux";
    }
}
