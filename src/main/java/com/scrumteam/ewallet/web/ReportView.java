package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Currency;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Synthèse journalière ou mensuelle (FR-10). Une ligne par devise, sans addition entre devises. */
public record ReportView(
        LocalDate from,
        LocalDate to,
        long transactionCount,
        List<Line> lines) {

    /**
     * transactionCount, sourceAmount, fees et taxes : transactions débitées dans cette devise.
     * commissions : commissions prélevées dans cette devise (devise reçue par le marchand).
     * walletBalance : total actuel des portefeuilles dans cette devise.
     */
    public record Line(
            Currency currency,
            long transactionCount,
            BigDecimal sourceAmount,
            BigDecimal fees,
            BigDecimal taxes,
            BigDecimal commissions,
            BigDecimal walletBalance) {
    }
}
