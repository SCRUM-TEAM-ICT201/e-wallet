package com.scrumteam.ewallet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.EnumMap;

/**
 * Logique métier de consultation et d’initialisation des portefeuilles. Les autorisations devront être contrôlées par la couche de sécurité.
 */
@Service
public class WalletService {

    // Dépendances injectées par Spring via le constructeur.
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;

    // Constructeur
    public WalletService(WalletRepository walletRepository,
                         UserRepository userRepository) {

        this.walletRepository = walletRepository;
        this.userRepository = userRepository;
    }

    // Initialiser les trois portefeuilles
    /**
     * Crée les portefeuilles manquants avec un solde initial de zéro.
     * La transaction regroupe les insertions et permet leur annulation en cas d’erreur non contrôlée.
     * @param user Utilisateur déjà enregistré en base.
     */
    @Transactional
    public void initialiserPortefeuilles(User user) {

        // Parcourt toutes les devises définies dans l’énumération.
        for (Currency currency : Currency.values()) {

            // Évite de recréer un portefeuille déjà présent.
            if (!walletRepository.existsByUserIdAndCurrency(
                    user.getId(), currency)) {

                Wallet wallet = new Wallet(
                    user, currency, BigDecimal.ZERO
                );

                // Enregistre le nouveau portefeuille via JPA.
                walletRepository.save(wallet);
            }
        }
    }

    // Recuperer les portefeuilles d'un utilisateur
    /**
     * Consulte les portefeuilles dans une transaction de lecture.
     * @param userId Identifiant du propriétaire.
     * @return Liste des portefeuilles.
     * @throws IllegalArgumentException si l’utilisateur est introuvable.
     */
    @Transactional(readOnly = true)
    public List<Wallet> getPortefeuilles(Long userId) {

        if (!userRepository.existsById(userId)) {
            throw new IllegalArgumentException(
                "Utilisateur introuvable"
            );
        }

        return walletRepository.findByUserId(userId);
    }

    // Recuperer tous les soldes
    /**
     * Associe chaque devise existante à son solde.
     * @param userId Identifiant du propriétaire.
     * @return Map des devises et soldes enregistrés.
     */
    @Transactional(readOnly = true)
    public Map<Currency, BigDecimal> getSoldes(Long userId) {

        // EnumMap est une Map spécialisée pour les clés de type enum.
        Map<Currency, BigDecimal> soldes =
                new EnumMap<>(Currency.class);

        for (Wallet wallet : getPortefeuilles(userId)) {
            soldes.put(
                wallet.getCurrency(),
                wallet.getBalance()
            );
        }

        return soldes;
    }

    // Recuperer le solde d'une devise precise
    /**
     * Consulte le solde d’un portefeuille précis.
     * @param userId Identifiant du propriétaire.
     * @param currency Devise recherchée.
     * @return Solde enregistré.
     * @throws IllegalArgumentException si le portefeuille est introuvable.
     */
    @Transactional(readOnly = true)
    public BigDecimal getSolde(Long userId, Currency currency) {

        // Optional permet de signaler explicitement l’absence du portefeuille.
        Wallet wallet = walletRepository
            .findByUserIdAndCurrency(userId, currency)
            .orElseThrow(() -> new IllegalArgumentException(
                "Portefeuille introuvable"
            ));

        return wallet.getBalance();
    }
}