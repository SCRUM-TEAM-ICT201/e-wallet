package com.scrumteam.ewallet;

import com.scrumteam.ewallet.service.calcul.MoneyUtils;
import com.scrumteam.ewallet.web.SampleData;
import com.scrumteam.ewallet.web.TransactionView.TransactionType;
import com.scrumteam.ewallet.web.TransferSettings;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Espace web du client connecté. */
@Controller
@RequestMapping("/client")
public class ClientController {

    private final UserService userService;
    private final WalletService walletService;

    public ClientController(UserService userService,
                            WalletService walletService) {
        this.userService = userService;
        this.walletService = walletService;
    }

    /**
     * Tableau de bord client.
     */
    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {

        User user = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable"));

        model.addAttribute("nomComplet", user.getFullName());
        Map<Currency, BigDecimal> soldes = walletService.getSoldes(user.getId());
        Map<String, BigDecimal> taux = TransferSettings.ratesInXaf();
        BigDecimal total = soldes.entrySet().stream()
                .map(s -> s.getValue().multiply(
                        taux.getOrDefault(s.getKey().name(), BigDecimal.ONE)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("soldes", soldes);
        model.addAttribute("totalXaf", MoneyUtils.arrondir(total, Currency.XAF));
        model.addAttribute("xaf", Currency.XAF);
        model.addAttribute("taux", taux);
        // TODO backend : dernières transactions de l'utilisateur connecté.
        model.addAttribute("transactions", SampleData.clientTransactions());

        return "client/dashboard";
    }

    /** Formulaire de transfert (FR-03). */
    @GetMapping("/transfert")
    public String afficherTransfert(Principal principal, Model model) {
        preparerTransfert(principal, model);
        return "client/transfert";
    }

    /**
     * Envoi d'un transfert (FR-03 à FR-08).
     * Démonstration : la saisie est contrôlée et l'écran « Envoyé » s'affiche,
     * mais aucun solde ne bouge tant que le service de transfert n'est pas raccordé.
     */
    @PostMapping("/transfert")
    public String envoyerTransfert(
            @RequestParam String destinataire,
            @RequestParam Currency deviseSource,
            @RequestParam Currency deviseCible,
            @RequestParam String montant,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        String identifiant = destinataire.trim();
        String erreur = controlerSaisie(identifiant, montant, principal.getName());

        Map<String, Object> saisie = Map.of(
                "destinataire", identifiant,
                "deviseSource", deviseSource,
                "deviseCible", deviseCible,
                "montant", montant);

        if (erreur != null) {
            preparerTransfert(principal, model);
            model.addAllAttributes(saisie);
            model.addAttribute("erreur", erreur);
            return "client/transfert";
        }

        // TODO backend : exécuter le transfert ici (solde, frais, taxe, conversion),
        //  puis renvoyer "redirect:/client/recu/" + id à la place des lignes suivantes.
        saisie.forEach(redirectAttributes::addFlashAttribute);
        redirectAttributes.addFlashAttribute("envoye", true);
        return "redirect:/client/transfert";
    }

    /** Message d'erreur, ou null si la saisie est valide. */
    private String controlerSaisie(String destinataire, String montant, String expediteur) {
        if (destinataire.isEmpty() || !userService.identifiantExiste(destinataire)) {
            return "Aucun compte ne correspond à ce destinataire.";
        }
        if (destinataire.equalsIgnoreCase(expediteur)) {
            return "Vous ne pouvez pas vous envoyer de l'argent à vous-même.";
        }
        if (!montant.matches("\\d{1,15}(\\.\\d{1,2})?") || new BigDecimal(montant).signum() == 0) {
            return "Saisissez un montant supérieur à zéro.";
        }
        return null;
    }

    /** Soldes réels ; taux et paramètres de calcul provisoires. */
    private void preparerTransfert(Principal principal, Model model) {

        User user = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable"));

        Map<Currency, BigDecimal> soldesOriginaux =
                walletService.getSoldes(user.getId());

        Map<String, BigDecimal> soldes = new LinkedHashMap<>();

        for (Currency devise : Currency.values()) {
            soldes.put(
                    devise.name(),
                    soldesOriginaux.getOrDefault(devise, BigDecimal.ZERO)
            );
        }

        model.addAttribute("soldes", soldes);
        TransferSettings.addTo(model);
        // TODO backend : derniers destinataires de l'utilisateur connecté.
        model.addAttribute("destinatairesRecents", SampleData.recentRecipients().stream()
                .filter(userService::identifiantExiste)
                .toList());
    }

    /** Historique du client connecté (FR-09), filtrable par type et par période. */
    @GetMapping("/historique")
    public String afficherHistorique(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
            Model model) {

        // TODO backend : transactions envoyées ou reçues par l'utilisateur connecté.
        model.addAttribute("transactions", SampleData.clientTransactions().stream()
                .filter(t -> type == null || t.type() == type)
                .filter(t -> du == null || !t.createdAt().toLocalDate().isBefore(du))
                .filter(t -> au == null || !t.createdAt().toLocalDate().isAfter(au))
                .toList());
        model.addAttribute("type", type);
        model.addAttribute("du", du);
        model.addAttribute("au", au);
        return "client/historique";
    }

    /** Reçu d'une transaction (FR-09). */
    @GetMapping({"/recu/{id}", "/historique/{id}"})
    public String afficherRecu(@PathVariable Long id, Model model) {

        // TODO backend : 404 aussi si la transaction n'appartient pas à l'utilisateur connecté.
        model.addAttribute("transaction", SampleData.clientTransactions().stream()
                .filter(t -> t.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        return "client/recu";
    }

    /** Ancien lien sans numéro : renvoie vers l'historique. */
    @GetMapping("/recu")
    public String recuSansNumero() {
        return "redirect:/client/historique";
    }

    /** API JSON du tableau de bord conservée. */
    @GetMapping("/api/dashboard")
    @ResponseBody
    public Map<String, Object> dashboardApi(Principal principal) {

        User user = userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Utilisateur introuvable"));

        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message", "Bienvenue dans votre espace client");
        resultat.put("id", user.getId());
        resultat.put("fullName", user.getFullName());
        resultat.put("role", user.getRole());
        resultat.put("soldes",
                walletService.getSoldes(user.getId()));

        return resultat;
    }
}
