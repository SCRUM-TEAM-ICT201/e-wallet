package com.scrumteam.ewallet.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One exchange rate: 1 fromCurrency = rate toCurrency. */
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

    // Required by JPA
    protected ExchangeRate() {
    }

    public ExchangeRate(Currency fromCurrency, Currency toCurrency,
                        BigDecimal rate, String updatedBy) {
        this.fromCurrency = fromCurrency;
        this.toCurrency = toCurrency;
        this.rate = rate;
        this.updatedBy = updatedBy;
        this.effectiveAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Currency getFromCurrency() { return fromCurrency; }
    public Currency getToCurrency() { return toCurrency; }
    public BigDecimal getRate() { return rate; }
    public LocalDateTime getEffectiveAt() { return effectiveAt; }
    public String getUpdatedBy() { return updatedBy; }
}
