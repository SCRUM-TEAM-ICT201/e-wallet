package com.scrumteam.ewallet;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;

/**
 * Gère les interactions entre les interfaces
 * client et administrateur et le service de recharge.
 */
@Controller
public class RechargeController {

    private final RechargeService rechargeService;

    public RechargeController(RechargeService rechargeService) {
        this.rechargeService = rechargeService;
    }

    // ==========================================
    // ESPACE CLIENT
    // ==========================================

    /**
     * Affiche le formulaire de recharge
     * et l'historique des demandes du client.
     */
    @GetMapping("/client/recharges")
    public String afficherRechargesClient(
            Principal principal,
            Model model) {

        model.addAttribute(
            "devises",
            Currency.values()
        );

        model.addAttribute(
            "demandes",
            rechargeService.consulterMesDemandes(
                principal.getName()
            )
        );

        return "client/recharges";
    }

    /**
     * Enregistre une nouvelle demande de recharge.
     */
    @PostMapping("/client/recharges")
    public String demanderRecharge(
            @RequestParam Currency currency,
            @RequestParam BigDecimal amount,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            rechargeService.demanderRecharge(
                principal.getName(),
                currency,
                amount
            );

            redirectAttributes.addFlashAttribute(
                "success",
                "Votre demande de recharge a été envoyée."
            );

        } catch (IllegalArgumentException
                | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                "error",
                e.getMessage()
            );
        }

        return "redirect:/client/recharges";
    }

    // ==========================================
    // ESPACE ADMINISTRATEUR
    // ==========================================

    /**
     * Affiche toutes les demandes de recharge.
     */
    @GetMapping("/admin/recharges")
    public String afficherRechargesAdmin(
            Principal principal,
            Model model) {

        model.addAttribute(
            "demandes",
            rechargeService.consulterToutesLesDemandes(
                principal.getName()
            )
        );

        return "admin/recharges";
    }

    /**
     * Approuve une demande et crédite le portefeuille.
     */
    @PostMapping("/admin/recharges/{id}/approuver")
    public String approuverRecharge(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            rechargeService.approuverRecharge(
                id,
                principal.getName()
            );

            redirectAttributes.addFlashAttribute(
                "success",
                "Recharge approuvée avec succès."
            );

        } catch (IllegalArgumentException
                | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                "error",
                e.getMessage()
            );
        }

        return "redirect:/admin/recharges";
    }

    /**
     * Refuse une demande sans modifier le solde.
     */
    @PostMapping("/admin/recharges/{id}/refuser")
    public String refuserRecharge(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            rechargeService.refuserRecharge(
                id,
                principal.getName()
            );

            redirectAttributes.addFlashAttribute(
                "success",
                "La demande de recharge a été refusée."
            );

        } catch (IllegalArgumentException
                | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                "error",
                e.getMessage()
            );
        }

        return "redirect:/admin/recharges";
    }
}