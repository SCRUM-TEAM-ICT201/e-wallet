package com.scrumteam.ewallet.service;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.RechargeRequest;
import com.scrumteam.ewallet.RechargeRequestRepository;
import com.scrumteam.ewallet.RechargeStatus;
import com.scrumteam.ewallet.Role;
import com.scrumteam.ewallet.User;
import com.scrumteam.ewallet.UserService;
import com.scrumteam.ewallet.UserStatus;
import com.scrumteam.ewallet.WalletRepository;

@Service
@Transactional(readOnly = true)
public class AdminDashboardService {

    private final UserService userService;
    private final WalletRepository walletRepository;
    private final RechargeRequestRepository rechargeRepository;

    public AdminDashboardService(
            UserService userService,
            WalletRepository walletRepository,
            RechargeRequestRepository rechargeRepository) {

        this.userService = userService;
        this.walletRepository = walletRepository;
        this.rechargeRepository = rechargeRepository;
    }

    public Map<String, Object> obtenirStatistiques() {

        List<User> utilisateurs =
                userService.getTousLesUtilisateurs();

        Map<String, Object> statistiques = new java.util.LinkedHashMap<>();

        // Statistiques des utilisateurs
        statistiques.put("totalUtilisateurs", utilisateurs.size());

        statistiques.put("nombreClients",
                utilisateurs.stream()
                        .filter(u -> u.getRole() == Role.CLIENT)
                        .count());

        statistiques.put("nombreMarchands",
                utilisateurs.stream()
                        .filter(u -> u.getRole() == Role.MERCHANT)
                        .count());

        statistiques.put("nombreAdmins",
                utilisateurs.stream()
                        .filter(u -> u.getRole() == Role.ADMIN)
                        .count());

        statistiques.put("nombreActifs",
                utilisateurs.stream()
                        .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                        .count());

        statistiques.put("nombreInactifs",
                utilisateurs.stream()
                        .filter(u -> u.getStatus() == UserStatus.INACTIVE)
                        .count());

        // Statistiques des portefeuilles
        statistiques.put("totalPortefeuilles",
                walletRepository.count());

        Map<Currency, BigDecimal> soldes =
                new EnumMap<>(Currency.class);

        for (Currency devise : Currency.values()) {
            soldes.put(
                    devise,
                    walletRepository.calculerSoldeTotalParDevise(devise)
            );
        }

        statistiques.put("soldesParDevise", soldes);

        // Statistiques des recharges
        statistiques.put("rechargesEnAttente",
                rechargeRepository.countByStatus(
                        RechargeStatus.EN_ATTENTE));

        statistiques.put("rechargesApprouvees",
                rechargeRepository.countByStatus(
                        RechargeStatus.APPROUVEE));

        statistiques.put("rechargesRefusees",
                rechargeRepository.countByStatus(
                        RechargeStatus.REFUSEE));

        // Cinq demandes les plus récentes
        List<RechargeRequest> demandesRecentes =
                rechargeRepository.findAllByOrderByCreatedAtDesc()
                        .stream()
                        .limit(5)
                        .collect(Collectors.toList());

        statistiques.put("demandesRecentes", demandesRecentes);

        return statistiques;
    }
}