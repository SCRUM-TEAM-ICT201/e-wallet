package com.scrumteam.ewallet;

import com.scrumteam.ewallet.exception.InvalidRateException;
import com.scrumteam.ewallet.service.calcul.MoneyUtils;
import com.scrumteam.ewallet.service.rate.ExchangeRateService;
import com.scrumteam.ewallet.service.transfer.TransferService;
import com.scrumteam.ewallet.web.TransactionView;
import com.scrumteam.ewallet.web.TransactionView.TransactionType;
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

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import com.scrumteam.ewallet.web.OperationView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Espace web du client connecté. */
@Controller
@RequestMapping("/client")
public class ClientController {

    private final UserService userService;
    private final WalletService walletService;
    private final ExchangeRateService exchangeRateService;
    private final TransferService transferService;
    private final RechargeService rechargeService;

    public ClientController(UserService userService,
                            WalletService walletService,
                            ExchangeRateService exchangeRateService,
                            TransferService transferService,
                            RechargeService rechargeService) {

        this.userService = userService;
        this.walletService = walletService;
        this.exchangeRateService = exchangeRateService;
        this.transferService = transferService;
        this.rechargeService = rechargeService;
    }

    /** Tableau de bord client. */
    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {

        User user = getUtilisateurConnecte(principal);

        // Récupérer les dernières transactions du client.
        var transactions = transferService.getRecentes(user.getId(), 5);

        // Conserver l'attribut existant pour la compatibilité.
        model.addAttribute("transactions", transactions);

        // Liste commune des opérations financières.
        List<OperationView> operations = new ArrayList<>();

        // Ajouter les transferts et les paiements.
        transactions.stream()
                .map(OperationView::depuisTransaction)
                .forEach(operations::add);

        // Ajouter uniquement les recharges approuvées.
        rechargeService.consulterMesDemandes(principal.getName())
                .stream()
                .filter(r -> r.getStatus().name().equals("APPROUVEE"))
                .filter(r -> r.getProcessedAt() != null)
                .map(OperationView::depuisRecharge)
                .forEach(operations::add);

        // Trier les opérations et conserver les cinq plus récentes.
        var operationsRecentes = operations.stream()
                .sorted(Comparator.comparing(OperationView::date).reversed())
                .limit(5)
                .toList();

        model.addAttribute("operationsRecentes", operationsRecentes);

        Map<Currency, BigDecimal> soldes = walletService.getSoldes(user.getId());
        Map<String, BigDecimal> taux = exchangeRateService.getRatesInXaf();
        BigDecimal total = soldes.entrySet().stream()
                .map(s -> s.getValue().multiply(
                        taux.getOrDefault(s.getKey().name(), BigDecimal.ONE)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("soldes", soldes);
        model.addAttribute("totalXaf", MoneyUtils.arrondir(total, Currency.XAF));
        model.addAttribute("xaf", Currency.XAF);
        model.addAttribute("taux", taux);
        model.addAttribute("transactions", transferService.getRecentes(user.getId(), 5));

        return "client/dashboard";
    }

    /** Formulaire de transfert (FR-03). */
    @GetMapping("/transfert")
    public String afficherTransfert(Principal principal, Model model) {
        preparerTransfert(principal, model);
        return "client/transfert";
    }

    /** Exécution d'un transfert réel et redirection vers le reçu (FR-03 à FR-08). */
    @PostMapping("/transfert")
    public String envoyerTransfert(
            @RequestParam String destinataire,
            @RequestParam Currency deviseSource,
            @RequestParam Currency deviseCible,
            @RequestParam String montant,
            Principal principal,
            Model model) {

        String identifiant = destinataire.trim();
        String montantNettoye = montant.trim();
        Map<String, Object> saisie = Map.of(
                "destinataire", identifiant,
                "deviseSource", deviseSource,
                "deviseCible", deviseCible,
                "montant", montantNettoye);

        if (!montantNettoye.matches("\\d{1,15}(\\.\\d{1,2})?")
                || new BigDecimal(montantNettoye).signum() <= 0) {
            preparerTransfert(principal, model);
            model.addAllAttributes(saisie);
            model.addAttribute("erreur", "Saisissez un montant supérieur à zéro.");
            return "client/transfert";
        }

        try {
            TransactionView tx = transferService.transferer(
                    principal.getName(),
                    identifiant,
                    deviseSource,
                    deviseCible,
                    new BigDecimal(montantNettoye));
            return "redirect:/client/recu/" + tx.id();
        } catch (IllegalArgumentException | InvalidRateException exception) {
            preparerTransfert(principal, model);
            model.addAllAttributes(saisie);
            model.addAttribute("erreur", exception.getMessage());
            return "client/transfert";
        }
    }

    /** Soldes réels, taux de change actifs et paramètres de calcul. */
    private void preparerTransfert(Principal principal, Model model) {

        User user = getUtilisateurConnecte(principal);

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
        model.addAttribute("taux", exchangeRateService.getRatesInXaf());

        // Taux réellement appliqués pour chaque conversion.
        model.addAttribute("tauxConversion",
                exchangeRateService.getTauxConversion());

        model.addAttribute("pctFrais", new BigDecimal("2.5"));
        model.addAttribute("fraisFixeXaf", new BigDecimal("100"));
        model.addAttribute("pctTaxe", transferService.getTaxRatePercent());
        model.addAttribute("pctCommission", transferService.getCommissionRatePercent());
        model.addAttribute("destinatairesRecents", transferService.getDestinatairesRecents(user.getId()));
    }


    /**
     * Historique des transactions et des demandes de recharge
     * appartenant au client connecté.
     */
    @GetMapping("/historique")
    public String afficherHistorique(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(defaultValue = "false") boolean recharge,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au,
            Principal principal,
            Model model) {

        User user = getUtilisateurConnecte(principal);

        // Le filtre recharge est prioritaire.
        if (recharge) {
            type = null;
        }

        // Récupérer les transactions sauf en mode recharge.
        var transactions = recharge
                ? java.util.List.<TransactionView>of()
                : transferService.getHistorique(user.getId(), type, du, au);

        // Récupérer les recharges uniquement dans les onglets concernés.
        var recharges = type == null
                ? rechargeService
                    .consulterMesDemandes(principal.getName())
                    .stream()
                    .filter(demande -> du == null
                        || !demande.getCreatedAt().toLocalDate().isBefore(du))
                    .filter(demande -> au == null
                        || !demande.getCreatedAt().toLocalDate().isAfter(au))
                    .toList()
                : java.util.List.<RechargeRequest>of();

        model.addAttribute("transactions", transactions);
        model.addAttribute("recharges", recharges);

        // Nombre total d'opérations affichées.
        model.addAttribute("nombreOperations",
                transactions.size() + recharges.size());

        // Conserver les filtres sélectionnés.
        model.addAttribute("type", type);
        model.addAttribute("recharge", recharge);
        model.addAttribute("du", du);
        model.addAttribute("au", au);

        return "client/historique";
    }


    /** Reçu d'une transaction (FR-09). */
    @GetMapping({"/recu/{id}", "/historique/{id}"})
    public String afficherRecu(@PathVariable Long id, Principal principal, Model model) {

        User user = getUtilisateurConnecte(principal);
        TransactionView tx = transferService.getRecu(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("transaction", tx);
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

        User user = getUtilisateurConnecte(principal);

        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message", "Bienvenue dans votre espace client");
        resultat.put("id", user.getId());
        resultat.put("fullName", user.getFullName());
        resultat.put("role", user.getRole());
        resultat.put("soldes",
                walletService.getSoldes(user.getId()));

        return resultat;
    }

    private User getUtilisateurConnecte(Principal principal) {
        return userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() -> new IllegalArgumentException("Utilisateur introuvable"));
    }
}
