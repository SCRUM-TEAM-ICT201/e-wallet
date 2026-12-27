package com.scrumteam.ewallet;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représente une demande de recharge fictive
 * effectuée par un client.
 */
@Entity
@Table(name = "recharge_requests")
public class RechargeRequest {

    // Identifiant unique de la demande.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Portefeuille que le client souhaite recharger.
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    // Montant demandé par le client.
    @NotNull
    @Positive
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    // État actuel de la demande.
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RechargeStatus status = RechargeStatus.EN_ATTENTE;

    // Date de création de la demande.
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Date de traitement par l'administrateur.
    private LocalDateTime processedAt;

    // Administrateur ayant traité la demande.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_by")
    private User processedBy;

    // Constructeur vide nécessaire à JPA.
    protected RechargeRequest() {
    }

    // Constructeur utilisé lors d'une nouvelle demande.
    public RechargeRequest(Wallet wallet, BigDecimal amount) {

        if (wallet == null || wallet.getCurrency() == null) {
            throw new IllegalArgumentException(
                "Le portefeuille est obligatoire"
            );
        }

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                "Le montant doit être strictement positif"
            );
        }

        // Définition du montant minimum selon la devise.
        BigDecimal montantMinimum = switch (wallet.getCurrency()) {
            case XAF -> new BigDecimal("100");
            case USD, EUR -> BigDecimal.ONE;
        };

        // Refus des demandes inférieures au minimum autorisé.
        if (amount.compareTo(montantMinimum) < 0) {
            throw new IllegalArgumentException(
                "Le montant minimum de recharge est de "
                + montantMinimum.toPlainString()
                + " " + wallet.getCurrency().name()
            );
        }

        // Vérification du nombre de décimales autorisé.
        if (amount.stripTrailingZeros().scale()
                > wallet.getCurrency().getFractionDigits()) {

            throw new IllegalArgumentException(
                "Nombre de décimales non autorisé"
            );
        }

        // Respect de la capacité de la colonne DECIMAL(19,2).
        if (amount.compareTo(
                new BigDecimal("99999999999999999.99")) > 0) {

            throw new IllegalArgumentException(
                "Le montant demandé est trop élevé"
            );
        }

        this.wallet = wallet;
        this.amount = amount;
        this.status = RechargeStatus.EN_ATTENTE;
    }

    // Exécuté automatiquement avant l'insertion en base.
    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /**
     * Enregistre la décision de l'administrateur.
     * Le crédit du portefeuille sera géré par le service.
     */
    public void traiter(RechargeStatus decision, User admin) {

        if (this.status != RechargeStatus.EN_ATTENTE) {
            throw new IllegalStateException(
                "Cette demande a déjà été traitée"
            );
        }

        if (admin == null
                || admin.getRole() != Role.ADMIN
                || admin.getStatus() != UserStatus.ACTIVE) {

            throw new IllegalArgumentException(
                "Un administrateur actif est obligatoire"
            );
        }

        if (decision != RechargeStatus.APPROUVEE
                && decision != RechargeStatus.REFUSEE) {

            throw new IllegalArgumentException(
                "Décision invalide"
            );
        }

        this.status = decision;
        this.processedBy = admin;
        this.processedAt = LocalDateTime.now();
    }

    // Getters

    public Long getId() {
        return id;
    }

    public Wallet getWallet() {
        return wallet;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public RechargeStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public User getProcessedBy() {
        return processedBy;
    }
}