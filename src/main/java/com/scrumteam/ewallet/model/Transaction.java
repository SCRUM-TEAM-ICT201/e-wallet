package com.scrumteam.ewallet.model;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.User;
import com.scrumteam.ewallet.web.TransactionView.TransactionType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Entité JPA représentant une transaction enregistrée (section 7 du TP). */
@Entity
@Table(name = "transactions")
public class Transaction {

    public enum Status { COMPLETED, FAILED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_user_id", nullable = false)
    private User sender;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "receiver_user_id", nullable = false)
    private User receiver;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 30)
    private TransactionType transactionType;

    @NotNull
    @Column(name = "source_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal sourceAmount;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "source_currency", nullable = false, length = 3)
    private Currency sourceCurrency;

    @NotNull
    @Column(name = "target_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal targetAmount;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "target_currency", nullable = false, length = 3)
    private Currency targetCurrency;

    @Column(name = "exchange_rate_used", precision = 19, scale = 10)
    private BigDecimal exchangeRateUsed;

    @NotNull
    @Column(name = "percentage_fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal percentageFee;

    @NotNull
    @Column(name = "fixed_fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal fixedFee;

    @NotNull
    @Column(name = "total_fee", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalFee;

    @NotNull
    @Column(name = "tax_rate", nullable = false, precision = 10, scale = 4)
    private BigDecimal taxRate;

    @NotNull
    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal taxAmount;

    @Column(name = "commission_rate", precision = 10, scale = 4)
    private BigDecimal commissionRate;

    @Column(name = "commission_amount", precision = 19, scale = 2)
    private BigDecimal commissionAmount;

    @NotNull
    @Column(name = "sender_debit", nullable = false, precision = 19, scale = 2)
    private BigDecimal senderDebit;

    @NotNull
    @Column(name = "receiver_credit", nullable = false, precision = 19, scale = 2)
    private BigDecimal receiverCredit;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Transaction() {
    }

    public Transaction(
            User sender,
            User receiver,
            TransactionType transactionType,
            BigDecimal sourceAmount,
            Currency sourceCurrency,
            BigDecimal targetAmount,
            Currency targetCurrency,
            BigDecimal exchangeRateUsed,
            BigDecimal percentageFee,
            BigDecimal fixedFee,
            BigDecimal totalFee,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal commissionRate,
            BigDecimal commissionAmount,
            BigDecimal senderDebit,
            BigDecimal receiverCredit,
            Status status,
            LocalDateTime createdAt) {
        this.sender = sender;
        this.receiver = receiver;
        this.transactionType = transactionType;
        this.sourceAmount = sourceAmount;
        this.sourceCurrency = sourceCurrency;
        this.targetAmount = targetAmount;
        this.targetCurrency = targetCurrency;
        this.exchangeRateUsed = exchangeRateUsed;
        this.percentageFee = percentageFee;
        this.fixedFee = fixedFee;
        this.totalFee = totalFee;
        this.taxRate = taxRate;
        this.taxAmount = taxAmount;
        this.commissionRate = commissionRate;
        this.commissionAmount = commissionAmount;
        this.senderDebit = senderDebit;
        this.receiverCredit = receiverCredit;
        this.status = status;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getSender() { return sender; }
    public User getReceiver() { return receiver; }
    public TransactionType getTransactionType() { return transactionType; }
    public BigDecimal getSourceAmount() { return sourceAmount; }
    public Currency getSourceCurrency() { return sourceCurrency; }
    public BigDecimal getTargetAmount() { return targetAmount; }
    public Currency getTargetCurrency() { return targetCurrency; }
    public BigDecimal getExchangeRateUsed() { return exchangeRateUsed; }
    public BigDecimal getPercentageFee() { return percentageFee; }
    public BigDecimal getFixedFee() { return fixedFee; }
    public BigDecimal getTotalFee() { return totalFee; }
    public BigDecimal getTaxRate() { return taxRate; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public BigDecimal getCommissionAmount() { return commissionAmount; }
    public BigDecimal getSenderDebit() { return senderDebit; }
    public BigDecimal getReceiverCredit() { return receiverCredit; }
    public Status getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
