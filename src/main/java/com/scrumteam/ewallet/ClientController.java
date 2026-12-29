
package com.scrumteam.ewallet;

import com.scrumteam.ewallet.exception.InvalidRateException;
import com.scrumteam.ewallet.service.calcul.MoneyUtils;
import com.scrumteam.ewallet.service.rate.ExchangeRateService;
import com.scrumteam.ewallet.service.transfer.TransferService;
import com.scrumteam.ewallet.web.TransactionView;
import com.scrumteam.ewallet.web.TransactionView.TransactionType;
import com.scrumteam.ewallet.web.OperationView;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.WebUtils;

import jakarta.servlet.http.HttpSession;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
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

    public ClientController(
            UserService userService,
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

        var transactions = transferService.getRecentes(
                user.getId(), 5);

        model.addAttribute("transactions", transactions);

        // Liste commune des opérations financières.
        List<OperationView> operations = new ArrayList<>();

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

        // Trier les opérations par date.
        var operationsRecentes = operations.stream()
                .sorted(Comparator.comparing(
                        OperationView::date).reversed())
                .limit(5)
                .toList();

        model.addAttribute(
                "operationsRecentes", operationsRecentes);

        Map<Currency, BigDecimal> soldes =
                walletService.getSoldes(user.getId());

        Map<String, BigDecimal> taux =
                exchangeRateService.getRatesInXaf();

        BigDecimal total = soldes.entrySet().stream()
                .map(s -> s.getValue().multiply(
                        taux.getOrDefault(
                                s.getKey().name(),
                                BigDecimal.ONE)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("soldes", soldes);
        model.addAttribute("totalXaf",
                MoneyUtils.arrondir(total, Currency.XAF));
        model.addAttribute("xaf", Currency.XAF);
        model.addAttribute("taux", taux);

        return "client/dashboard";
    }

    /**
     * Confirmation temporaire du bénéficiaire.
     * Conservée uniquement dans la session serveur.
     */
    private record ConfirmationDestinataire(
            Long expediteurId,
            Long destinataireId,
            String identifiant,
            Instant expiration
    ) {}

    /** Formulaire de transfert. */
    @GetMapping("/transfert")
    public String afficherTransfert(
            Principal principal, Model model) {

        preparerTransfert(principal, model);

        return "client/transfert";
    }

    /**
     * Vérification du bénéficiaire avant confirmation.
     */
    @GetMapping("/api/destinataire")
    @ResponseBody
    public ResponseEntity<?> verifierDestinataire(
            @RequestParam String identifiant,
            Principal principal,
            HttpSession session) {

        synchronized (WebUtils.getSessionMutex(session)) {

            // Invalider la confirmation précédente.
            session.removeAttribute("destinataireVerifie");

            Instant maintenant = Instant.now();

            Instant debut = (Instant)
                    session.getAttribute("verificationDebut");

            Integer nombre = (Integer)
                    session.getAttribute("verificationNombre");

            // Limiter les recherches à 20 par minute.
            if (debut == null
                    || !maintenant.isBefore(debut.plusSeconds(60))) {

                session.setAttribute(
                        "verificationDebut", maintenant);

                nombre = 0;
            }

            if (nombre != null && nombre >= 20) {

                return ResponseEntity.status(429)
                        .header("Cache-Control", "no-store")
                        .body(Map.of(
                                "erreur",
                                "Trop de recherches. Réessayez dans une minute."
                        ));
            }

            session.setAttribute(
                    "verificationNombre",
                    nombre == null ? 1 : nombre + 1
            );

            try {

                var destinataire =
                        transferService.verifierDestinataire(
                                principal.getName(),
                                identifiant
                        );

                // Confirmation valable pendant cinq minutes.
                session.setAttribute(
                        "destinataireVerifie",
                        new ConfirmationDestinataire(
                                getUtilisateurConnecte(principal).getId(),
                                destinataire.id(),
                                destinataire.identifiant(),
                                Instant.now().plusSeconds(300)
                        )
                );

                return ResponseEntity.ok()
                        .header("Cache-Control", "no-store")
                        .body(destinataire);

            } catch (IllegalArgumentException exception) {

                return ResponseEntity.badRequest()
                        .header("Cache-Control", "no-store")
                        .body(Map.of(
                                "erreur",
                                exception.getMessage()
                        ));
            }
        }
    }

    /**
     * Exécution du transfert après vérification obligatoire
     * du bénéficiaire côté serveur.
     */
    @PostMapping("/transfert")
    public String envoyerTransfert(
            @RequestParam String destinataire,
            @RequestParam Currency deviseSource,
            @RequestParam Currency deviseCible,
            @RequestParam String montant,
            Principal principal,
            HttpSession session,
            Model model) {

        String identifiant = destinataire.trim();
        String montantNettoye = montant.trim();

        Map<String, Object> saisie = Map.of(
                "destinataire", identifiant,
                "deviseSource", deviseSource,
                "deviseCible", deviseCible,
                "montant", montantNettoye
        );

        // Vérifier le format du montant.
        if (!montantNettoye.matches("\\d{1,15}(\\.\\d{1,2})?")
                || new BigDecimal(montantNettoye).signum() <= 0) {

            preparerTransfert(principal, model);
            model.addAllAttributes(saisie);

            model.addAttribute(
                    "erreur",
                    "Saisissez un montant supérieur à zéro."
            );

            return "client/transfert";
        }

        try {

            ConfirmationDestinataire confirmation;

            // Récupérer puis consommer la confirmation.
            synchronized (WebUtils.getSessionMutex(session)) {

                confirmation = (ConfirmationDestinataire)
                        session.getAttribute("destinataireVerifie");

                // Empêcher la réutilisation de la confirmation.
                session.removeAttribute("destinataireVerifie");
            }

            // Vérifier la présence, la validité et le propriétaire
            // de la confirmation.
            if (confirmation == null
                    || !Instant.now().isBefore(
                            confirmation.expiration())
                    || !confirmation.expediteurId().equals(
                            getUtilisateurConnecte(principal).getId())
                    || !confirmation.identifiant().equals(identifiant)) {

                throw new IllegalArgumentException(
                        "Veuillez vérifier à nouveau le destinataire."
                );
            }

            // Exécuter le transfert avec l'identifiant unique
            // du bénéficiaire précédemment vérifié.
            TransactionView tx = transferService.transfererConfirme(
                    principal.getName(),
                    identifiant,
                    deviseSource,
                    deviseCible,
                    new BigDecimal(montantNettoye),
                    confirmation.destinataireId()
            );

            return "redirect:/client/recu/" + tx.id();

        } catch (IllegalArgumentException | InvalidRateException exception) {

            preparerTransfert(principal, model);
            model.addAllAttributes(saisie);
            model.addAttribute("erreur", exception.getMessage());

            return "client/transfert";
        }
    }

    /** Soldes, taux actifs et paramètres de calcul. */
    private void preparerTransfert(
            Principal principal, Model model) {

        User user = getUtilisateurConnecte(principal);

        Map<Currency, BigDecimal> soldesOriginaux =
                walletService.getSoldes(user.getId());

        Map<String, BigDecimal> soldes = new LinkedHashMap<>();

        for (Currency devise : Currency.values()) {

            soldes.put(
                    devise.name(),
                    soldesOriginaux.getOrDefault(
                            devise, BigDecimal.ZERO)
            );
        }

        model.addAttribute("soldes", soldes);

        model.addAttribute(
                "taux",
                exchangeRateService.getRatesInXaf()
        );

        model.addAttribute(
                "tauxConversion",
                exchangeRateService.getTauxConversion()
        );

        model.addAttribute(
                "pctFrais", new BigDecimal("2.5"));

        model.addAttribute(
                "fraisFixeXaf", new BigDecimal("100"));

        model.addAttribute(
                "pctTaxe",
                transferService.getTaxRatePercent()
        );

        model.addAttribute(
                "pctCommission",
                transferService.getCommissionRatePercent()
        );

        model.addAttribute(
                "destinatairesRecents",
                transferService.getDestinatairesRecents(user.getId())
        );
    }

    /** Historique des transactions et des recharges. */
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

        var transactions = recharge
                ? List.<TransactionView>of()
                : transferService.getHistorique(
                        user.getId(), type, du, au);

        var recharges = type == null
                ? rechargeService
                    .consulterMesDemandes(principal.getName())
                    .stream()
                    .filter(demande -> du == null
                        || !demande.getCreatedAt()
                            .toLocalDate().isBefore(du))
                    .filter(demande -> au == null
                        || !demande.getCreatedAt()
                            .toLocalDate().isAfter(au))
                    .toList()
                : List.<RechargeRequest>of();

        model.addAttribute("transactions", transactions);
        model.addAttribute("recharges", recharges);

        model.addAttribute(
                "nombreOperations",
                transactions.size() + recharges.size()
        );

        model.addAttribute("type", type);
        model.addAttribute("recharge", recharge);
        model.addAttribute("du", du);
        model.addAttribute("au", au);

        return "client/historique";
    }

    /** Reçu d'une transaction. */
    @GetMapping({"/recu/{id}", "/historique/{id}"})
    public String afficherRecu(
            @PathVariable Long id,
            Principal principal,
            Model model) {

        User user = getUtilisateurConnecte(principal);

        TransactionView tx = transferService
                .getRecu(id, user.getId())
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND));

        model.addAttribute("transaction", tx);

        return "client/recu";
    }

    /** Redirection vers l'historique. */
    @GetMapping("/recu")
    public String recuSansNumero() {

        return "redirect:/client/historique";
    }

    /** API JSON du tableau de bord. */
    @GetMapping("/api/dashboard")
    @ResponseBody
    public Map<String, Object> dashboardApi(Principal principal) {

        User user = getUtilisateurConnecte(principal);

        Map<String, Object> resultat = new LinkedHashMap<>();

        resultat.put("message", "Bienvenue dans votre espace client");
        resultat.put("id", user.getId());
        resultat.put("fullName", user.getFullName());
        resultat.put("role", user.getRole());

        resultat.put(
                "soldes",
                walletService.getSoldes(user.getId())
        );

        return resultat;
    }

    /** Récupération de l'utilisateur authentifié. */
    private User getUtilisateurConnecte(Principal principal) {

        return userService
                .rechercherParIdentifiant(principal.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Utilisateur introuvable"));
    }
}
