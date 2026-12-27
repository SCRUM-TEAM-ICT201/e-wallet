package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Currency;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Taux affiché : 1 fromCurrency = rate toCurrency (table "exchange_rates" de la fiche). */
public record ExchangeRateView(
        Long id,
        Currency fromCurrency,
        Currency toCurrency,
        BigDecimal rate,
        LocalDateTime effectiveAt,
        String updatedBy) {
}
