package com.scrumteam.ewallet.model;

import com.scrumteam.ewallet.Currency;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Taux de change : 1 fromCurrency = rate toCurrency (FR-02). */
@Entity
@Table(name = "exchange_rates")
public class ExchangeRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Currency fromCurrency;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3)
    private Currency toCurrency;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 19, scale = 10)
    private BigDecimal rate;

    @NotNull
    @Column(nullable = false)
    private LocalDateTime effectiveAt;

    @Column(length = 100)
    private String updatedBy;

    protected ExchangeRate() {
    }

    public ExchangeRate(Currency fromCurrency, Currency toCurrency,
                        BigDecimal rate, String updatedBy) {
        this(fromCurrency, toCurrency, rate, LocalDateTime.now(), updatedBy);
    }

    public ExchangeRate(Currency fromCurrency, Currency toCurrency,
                        BigDecimal rate, LocalDateTime effectiveAt, String updatedBy) {
        this.fromCurrency = fromCurrency;
        this.toCurrency = toCurrency;
        this.rate = rate;
        this.effectiveAt = effectiveAt != null ? effectiveAt : LocalDateTime.now();
        this.updatedBy = updatedBy;
    }

    public Long getId() { return id; }
    public Currency getFromCurrency() { return fromCurrency; }
    public Currency getToCurrency() { return toCurrency; }
    public BigDecimal getRate() { return rate; }
    public LocalDateTime getEffectiveAt() { return effectiveAt; }
    public String getUpdatedBy() { return updatedBy; }
}
