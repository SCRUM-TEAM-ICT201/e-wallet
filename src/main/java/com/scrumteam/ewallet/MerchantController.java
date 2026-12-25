package com.scrumteam.ewallet;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;

/** Espace web du marchand connecté. */
@Controller
@RequestMapping("/merchant")
public class MerchantController {
    private final UserService userService;
    private final WalletService walletService;

    public MerchantController(UserService userService, WalletService walletService) {
        this.userService = userService;
        this.walletService = walletService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        User user = userService.rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("Marchand introuvable"));
        model.addAttribute("nomComplet", user.getFullName());
        model.addAttribute("soldes", walletService.getSoldes(user.getId()));
        return "merchant/dashboard";
    }
}
