package com.scrumteam.ewallet;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.List;

/**
 * Service responsable de la gestion des utilisateurs.
 *
 * Il assure la création des comptes, la recherche
 * des utilisateurs et l'initialisation des portefeuilles.
 */
@Service
public class UserService {

    // Permet d'accéder aux utilisateurs dans la base de données.
    private final UserRepository userRepository;

    // Permet de créer les portefeuilles des utilisateurs.
    private final WalletService walletService;

    // Permet de hacher les mots de passe avec BCrypt.
    private final PasswordEncoder passwordEncoder;

    /**
     * Constructeur utilisé par Spring pour injecter
     * automatiquement les dépendances nécessaires.
     */
    public UserService(UserRepository userRepository,
                       WalletService walletService,
                       PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.walletService = walletService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Crée un utilisateur et initialise ses portefeuilles.
     *
     * @param fullName Nom complet de l'utilisateur.
     * @param identifiant Email ou nom d'utilisateur.
     * @param password Mot de passe en clair.
     * @param role Rôle attribué à l'utilisateur.
     * @return L'utilisateur enregistré.
     */
    @Transactional
    public User creerUtilisateur(String fullName,
                                 String identifiant,
                                 String password,
                                 Role role) {

        // Vérification des informations obligatoires.
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(
                "Le nom complet est obligatoire"
            );
        }

        if (identifiant == null || identifiant.isBlank()) {
            throw new IllegalArgumentException(
                "L'identifiant est obligatoire"
            );
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                "Le mot de passe est obligatoire"
            );
        }

        if (role == null) {
            throw new IllegalArgumentException(
                "Le role est obligatoire"
            );
        }

        // Suppression des espaces inutiles.
        fullName = fullName.trim();
        identifiant = identifiant.trim();

        // Vérification de l'unicité de l'identifiant.
        if (userRepository.existsByEmailOrUsername(identifiant)) {
            throw new IllegalArgumentException(
                "Cet identifiant est deja utilise"
            );
        }

        // Hachage du mot de passe avant son enregistrement.
        String passwordHash = passwordEncoder.encode(password);

        // Création de l'objet utilisateur.
        User user = new User(
            fullName,
            identifiant,
            passwordHash,
            role
        );

        // Enregistrement de l'utilisateur dans la base.
        User utilisateurEnregistre = userRepository.save(user);

        // Création automatique des portefeuilles XAF, USD et EUR.
        walletService.initialiserPortefeuilles(
            utilisateurEnregistre
        );

        return utilisateurEnregistre;
    }

    /**
     * Recherche un utilisateur par son identifiant unique.
     *
     * @param id Identifiant numérique de l'utilisateur.
     * @return L'utilisateur correspondant.
     */
    @Transactional(readOnly = true)
    public User getUtilisateur(Long id) {

        return userRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException(
                "Utilisateur introuvable"
            ));
    }

    /**
     * Recherche un utilisateur par son email
     * ou son nom d'utilisateur.
     *
     * @param identifiant Email ou nom d'utilisateur.
     * @return Un Optional contenant éventuellement l'utilisateur.
     */
    @Transactional(readOnly = true)
    public Optional<User> rechercherParIdentifiant(
            String identifiant) {

        return userRepository.findByEmailOrUsername(
            identifiant
        );
    }

    /**
     * Vérifie si un identifiant est déjà utilisé.
     *
     * @param identifiant Email ou nom d'utilisateur.
     * @return true si l'identifiant existe, sinon false.
     */
    @Transactional(readOnly = true)
    public boolean identifiantExiste(String identifiant) {

        return userRepository.existsByEmailOrUsername(
            identifiant
        );
    }

    /**
     * Récupère tous les utilisateurs enregistrés.
     *
     * Cette méthode sera notamment utile pour
     * le tableau de bord de l'administrateur.
     *
     * @return La liste des utilisateurs.
     */
    @Transactional(readOnly = true)
    public List<User> getTousLesUtilisateurs() {

        return userRepository.findAll();
    }
}