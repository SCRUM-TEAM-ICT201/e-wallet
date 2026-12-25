package com.scrumteam.ewallet;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Initialise les comptes et les portefeuilles de démonstration.
 *
 * Cette classe est exécutée automatiquement au démarrage
 * de Spring Boot lorsque le profil demo est activé.
 *
 * Elle permet de tester l'authentification, les rôles,
 * les soldes et les restrictions d'accès.
 */
@Component
@Profile("demo")
public class DataInitializer implements CommandLineRunner {

    // Service responsable de la création des utilisateurs.
    private final UserService userService;

    // Repository permettant de modifier les portefeuilles.
    private final WalletRepository walletRepository;

    // Repository permettant de modifier les utilisateurs.
    private final UserRepository userRepository;

    /**
     * Injection des dépendances nécessaires.
     */
    public DataInitializer(UserService userService,
                           WalletRepository walletRepository,
                           UserRepository userRepository) {

        this.userService = userService;
        this.walletRepository = walletRepository;
        this.userRepository = userRepository;
    }

    /**
     * Méthode exécutée automatiquement au démarrage.
     *
     * Toutes les opérations sont regroupées dans une
     * transaction afin d'éviter une initialisation partielle.
     */
    @Override
    @Transactional
    public void run(String... args) {

        // Création du compte client Amina.
        creerCompteDemo(
            "Amina",
            "amina",
            "Amina@2026",
            Role.CLIENT,
            UserStatus.ACTIVE,
            Currency.XAF,
            new BigDecimal("250000.00")
        );

        // Création du compte client Daniel.
        creerCompteDemo(
            "Daniel",
            "daniel",
            "Daniel@2026",
            Role.CLIENT,
            UserStatus.ACTIVE,
            Currency.USD,
            new BigDecimal("1250.00")
        );

        // Création du compte marchand.
        creerCompteDemo(
            "Marchand",
            "marchand",
            "Marchand@2026",
            Role.MERCHANT,
            UserStatus.ACTIVE,
            Currency.XAF,
            BigDecimal.ZERO
        );

        // Création du compte administrateur.
        creerCompteDemo(
            "Administrateur",
            "admin",
            "Admin@2026",
            Role.ADMIN,
            UserStatus.ACTIVE,
            Currency.XAF,
            BigDecimal.ZERO
        );

        // Création d'un compte inactif pour tester
        // le refus de connexion par Spring Security.
        creerCompteDemo(
            "Utilisateur inactif",
            "inactif",
            "Inactif@2026",
            Role.CLIENT,
            UserStatus.INACTIVE,
            Currency.XAF,
            BigDecimal.ZERO
        );
    }

    /**
     * Crée un compte de démonstration s'il n'existe pas.
     *
     * @param nom Nom complet de l'utilisateur.
     * @param identifiant Identifiant de connexion.
     * @param password Mot de passe de démonstration.
     * @param role Rôle de l'utilisateur.
     * @param status Statut du compte.
     * @param currency Devise à alimenter.
     * @param soldeInitial Montant initial du portefeuille.
     */
    private void creerCompteDemo(
            String nom,
            String identifiant,
            String password,
            Role role,
            UserStatus status,
            Currency currency,
            BigDecimal soldeInitial) {

        // Ne rien modifier si le compte existe déjà.
        // Cela protège notamment les soldes existants.
        if (userService.identifiantExiste(identifiant)) {
            return;
        }

        // Création du compte avec un mot de passe haché
        // et initialisation automatique des trois portefeuilles.
        User user = userService.creerUtilisateur(
            nom,
            identifiant,
            password,
            role
        );

        // Attribution du statut souhaité.
        user.setStatus(status);
        userRepository.save(user);

        // Recherche du portefeuille à alimenter.
        Wallet wallet = walletRepository
            .findByUserIdAndCurrency(user.getId(), currency)
            .orElseThrow(() -> new IllegalStateException(
                "Portefeuille de demonstration introuvable"
            ));

        // Attribution du solde initial.
        wallet.setBalance(soldeInitial);

        // Enregistrement du portefeuille dans H2.
        walletRepository.save(wallet);
    }
}