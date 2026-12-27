package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Currency;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Gestion des taux de change par l'administrateur (FR-02). */
@Controller
@RequestMapping("/admin/taux")
public class ExchangeRateController {

    @GetMapping
    public String afficherTaux(Model model) {
        // TODO backend : taux enregistrés, du plus récent au plus ancien.
        model.addAttribute("taux", SampleData.exchangeRates());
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
            RedirectAttributes redirectAttributes) {

        // TODO backend : valider et enregistrer, puis attribut flash "success".
        redirectAttributes.addFlashAttribute("error",
                "Le service des taux n'est pas encore raccordé : aucun taux n'a été enregistré.");
        return "redirect:/admin/taux";
    }
}
