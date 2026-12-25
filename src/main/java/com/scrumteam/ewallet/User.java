package com.scrumteam.ewallet;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * Entité JPA représentant un utilisateur. @Entity permet sa persistance et @Table fixe le nom de la table.
 */
@Entity
@Table(name = "users")
public class User {

    // Clé primaire générée automatiquement par la base de données.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Nom complet obligatoire : ni null, ni vide, ni uniquement des espaces.
    @NotBlank
    @Column(nullable = false)
    private String fullName;

    // Identifiant de connexion obligatoire et unique (email ou pseudo).
    @NotBlank
    @Column(nullable = false, unique = true)
    private String emailOrUsername;

    // Hachage du mot de passe, jamais le mot de passe en clair.
    @NotBlank
    @Column(nullable = false)
    private String passwordHash;

    // Rôle obligatoire, stocké sous son nom plutôt que son numéro.
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    // Statut obligatoire ; tout nouvel objet est actif par défaut.
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserStatus status = UserStatus.ACTIVE;

    // Date de création non modifiable par les mises à jour JPA.
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Constructeur vide
    // Constructeur sans argument nécessaire à JPA.
    public User() {
    }

    // Constructeur avec paramètres
    // Initialise les informations du compte ; le hachage doit être fourni par l’appelant.
    public User(String fullName, String emailOrUsername,
                String passwordHash, Role role) {

        this.fullName = fullName;
        this.emailOrUsername = emailOrUsername;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    // Callback exécuté avant la première insertion en base.
    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Getters et setters

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmailOrUsername() {
        return emailOrUsername;
    }

    public void setEmailOrUsername(String emailOrUsername) {
        this.emailOrUsername = emailOrUsername;
    }

    // Réservé aux traitements internes : ne pas exposer ce hachage dans une réponse web.
    public String getPasswordHash() {
        return passwordHash;
    }

    // Attend un hachage déjà calculé, pas un mot de passe brut.
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public void setStatus(UserStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}