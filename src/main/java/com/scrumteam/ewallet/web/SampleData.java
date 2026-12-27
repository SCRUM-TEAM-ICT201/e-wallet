package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.web.TransactionView.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * PROVISOIRE : données d'exemple des pages dont le service n'existe pas encore.
 * À supprimer une fois les services raccordés (voir docs/INTEGRATION-FRONTEND.md).
 * La transaction n° 1 reprend l'exemple de la fiche de TP (section 6).
 */
public final class SampleData {

    private static final String CLIENT = "Amina";
    private static final BigDecimal TAX_RATE = new BigDecimal("19.25");

    private SampleData() {
    }

    public static List<TransactionView> transactions() {
        LocalDate today = LocalDate.now();
        return List.of(
                new TransactionView(4L, today.atTime(11, 20), TransactionType.MERCHANT_PAYMENT,
                        "Daniel", "Marchand", n("120"), Currency.USD, n("110.77"), Currency.EUR,
                        n("0.923077"), n("3.00"), n("0.17"), n("3.17"), TAX_RATE, n("0.61"),
                        n("1"), n("1.11"), n("123.78"), n("109.66"), false),
                new TransactionView(3L, today.atTime(9, 5), TransactionType.MERCHANT_PAYMENT,
                        CLIENT, "Marchand", n("25000"), Currency.XAF, n("25000"), Currency.XAF,
                        null, n("625"), n("100"), n("725"), TAX_RATE, n("140"),
                        n("1"), n("250"), n("25865"), n("24750"), false),
                new TransactionView(2L, today.minusDays(1).atTime(16, 42), TransactionType.TRANSFER,
                        "Daniel", CLIENT, n("50"), Currency.USD, n("30000"), Currency.XAF,
                        n("600"), n("1.25"), n("0.17"), n("1.42"), TAX_RATE, n("0.27"),
                        null, null, n("51.69"), n("30000"), true),
                new TransactionView(1L, today.minusDays(2).atTime(10, 15), TransactionType.TRANSFER,
                        CLIENT, "Daniel", n("10000"), Currency.XAF, n("16.67"), Currency.USD,
                        n("600"), n("250"), n("100"), n("350"), TAX_RATE, n("67"),
                        null, null, n("10417"), n("16.67"), false));
    }

    public static List<TransactionView> clientTransactions() {
        return transactions().stream()
                .filter(t -> CLIENT.equals(t.sender()) || CLIENT.equals(t.receiver()))
                .toList();
    }

    /** Identifiants des derniers destinataires, proposés dans le formulaire de transfert. */
    public static List<String> recentRecipients() {
        return List.of("daniel", "marchand");
    }

    public static List<TransactionView> merchantPayments() {
        return transactions().stream()
                .filter(t -> t.type() == TransactionType.MERCHANT_PAYMENT)
                .toList();
    }

    public static List<ExchangeRateView> exchangeRates() {
        LocalDateTime date = LocalDate.now().minusDays(7).atTime(8, 0);
        return List.of(
                new ExchangeRateView(1L, Currency.USD, Currency.XAF, n("600"), date, "admin"),
                new ExchangeRateView(2L, Currency.EUR, Currency.XAF, n("650"), date, "admin"));
    }

    public static ReportView report(LocalDate from, LocalDate to) {
        List<TransactionView> period = transactions().stream()
                .filter(t -> !t.createdAt().toLocalDate().isBefore(from)
                        && !t.createdAt().toLocalDate().isAfter(to))
                .toList();

        List<ReportView.Line> lines = Arrays.stream(Currency.values())
                .map(c -> {
                    Predicate<TransactionView> debited = t -> t.sourceCurrency() == c;
                    return new ReportView.Line(
                            c,
                            period.stream().filter(debited).count(),
                            sum(period, debited, TransactionView::sourceAmount),
                            sum(period, debited, TransactionView::totalFee),
                            sum(period, debited, TransactionView::taxAmount),
                            sum(period, t -> t.targetCurrency() == c && t.commissionAmount() != null,
                                    TransactionView::commissionAmount),
                            switch (c) {
                                case XAF -> n("268468");
                                case USD -> n("1091.20");
                                case EUR -> n("109.66");
                            });
                })
                .toList();

        return new ReportView(from, to, period.size(), lines);
    }

    private static BigDecimal sum(List<TransactionView> list, Predicate<TransactionView> filter,
                                  Function<TransactionView, BigDecimal> field) {
        return list.stream().filter(filter).map(field).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal n(String value) {
        return new BigDecimal(value);
    }
}
