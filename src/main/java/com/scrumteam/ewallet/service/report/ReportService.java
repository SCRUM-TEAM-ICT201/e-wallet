package com.scrumteam.ewallet.service.report;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.Wallet;
import com.scrumteam.ewallet.WalletRepository;
import com.scrumteam.ewallet.model.Transaction;
import com.scrumteam.ewallet.repository.TransactionRepository;
import com.scrumteam.ewallet.service.calcul.MoneyUtils;
import com.scrumteam.ewallet.web.ReportView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Service de génération des synthèses journalières et mensuelles (FR-10). */
@Service
public class ReportService {

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;

    public ReportService(TransactionRepository transactionRepository,
                         WalletRepository walletRepository) {
        this.transactionRepository = transactionRepository;
        this.walletRepository = walletRepository;
    }

    /** Calcule la synthèse entre {@code debut} et {@code fin} inclus, sans mélanger les devises. */
    @Transactional(readOnly = true)
    public ReportView genererRapport(LocalDate debut, LocalDate fin) {
        LocalDateTime start = debut.atStartOfDay();
        LocalDateTime end = fin.atTime(LocalTime.MAX);

        List<Transaction> transactions = transactionRepository
                .findByStatusAndCreatedAtBetweenOrderByCreatedAtDescIdDesc(
                        Transaction.Status.COMPLETED, start, end);

        Map<Currency, BigDecimal> soldesParDevise = new EnumMap<>(Currency.class);
        for (Currency c : Currency.values()) {
            soldesParDevise.put(c, BigDecimal.ZERO);
        }
        for (Wallet w : walletRepository.findAll()) {
            soldesParDevise.merge(w.getCurrency(), w.getBalance(), BigDecimal::add);
        }

        List<ReportView.Line> lines = new ArrayList<>();
        for (Currency devise : Currency.values()) {
            long count = 0;
            BigDecimal sourceAmount = BigDecimal.ZERO;
            BigDecimal fees = BigDecimal.ZERO;
            BigDecimal taxes = BigDecimal.ZERO;
            BigDecimal commissions = BigDecimal.ZERO;

            for (Transaction t : transactions) {
                if (t.getSourceCurrency() == devise) {
                    count++;
                    sourceAmount = sourceAmount.add(t.getSourceAmount());
                    fees = fees.add(t.getTotalFee());
                    taxes = taxes.add(t.getTaxAmount());
                }
                if (t.getTargetCurrency() == devise && t.getCommissionAmount() != null) {
                    commissions = commissions.add(t.getCommissionAmount());
                }
            }

            lines.add(new ReportView.Line(
                    devise,
                    count,
                    MoneyUtils.arrondir(sourceAmount, devise),
                    MoneyUtils.arrondir(fees, devise),
                    MoneyUtils.arrondir(taxes, devise),
                    MoneyUtils.arrondir(commissions, devise),
                    MoneyUtils.arrondir(soldesParDevise.get(devise), devise)));
        }

        return new ReportView(debut, fin, transactions.size(), lines);
    }
}
