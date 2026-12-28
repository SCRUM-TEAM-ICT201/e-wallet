package com.scrumteam.ewallet;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/**
 * Entité JPA représentant un portefeuille dans une devise. La contrainte unique interdit deux portefeuilles de même devise pour un utilisateur.
 */
@Entity
@Table(
    name = "wallets",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "currency"})
    }
)
public class Wallet {

    // Solde maximal représentable par DECIMAL(19,2).
    public static final BigDecimal MAX_BALANCE =
            new BigDecimal("99999999999999999.99");

    // Identifiant unique généré par la base.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Plusieurs portefeuilles peuvent appartenir au même utilisateur.
    // LAZY diffère le chargement de l’utilisateur ; user_id est la clé étrangère.
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // Devise obligatoire, enregistrée sous son nom (XAF, USD ou EUR).
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Currency currency;

    // Solde obligatoire et positif ou égal à zéro. BigDecimal évite les erreurs des flottants.
    // La colonne accepte 19 chiffres au total, dont 2 après la virgule.
    @NotNull
    @PositiveOrZero
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    // Constructeur vide
    // Constructeur sans argument nécessaire à JPA.
    public Wallet() {
    }

    // Constructeur avec paramètres
    // Initialise le portefeuille et valide le solde via setBalance.
    public Wallet(User user, Currency currency,
                  BigDecimal balance) {
        this.user = user;
        this.currency = currency;
        setBalance(balance);
    }

    // Getters et setters

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Currency getCurrency() {
        return currency;
    }

    public void setCurrency(Currency currency) {
        this.currency = currency;
    }

    public BigDecimal getBalance() {
        return balance;
    }


    /**
     * Modifie le solde après vérification des contraintes financières.
     */
    public void setBalance(BigDecimal balance) {

        // Le solde doit être renseigné et non négatif.
        if (balance == null || balance.signum() < 0) {
            throw new IllegalArgumentException(
                    "Le solde ne peut pas être null ou négatif."
            );
        }

        // Vérifier la capacité maximale de la base de données.
        if (balance.compareTo(MAX_BALANCE) > 0) {
            throw new IllegalArgumentException(
                    "Le solde maximal autorisé serait dépassé."
            );
        }

        // Respecter la précision de la devise.
        if (currency != null
                && balance.stripTrailingZeros().scale()
                    > currency.getFractionDigits()) {

            throw new IllegalArgumentException(
                    "Le solde contient trop de décimales pour "
                            + currency + "."
            );
        }

        this.balance = balance;
    }

}