
package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Currency;
import com.scrumteam.ewallet.RechargeRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représentation commune des opérations financières
 * affichées sur le tableau de bord du client.
 */
public record OperationView(
        Long id,
        LocalDateTime date,
        String titre,
        String description,
        BigDecimal montant,
        Currency devise,
        boolean credit,
        boolean recharge,
        BigDecimal fraisEtTaxe,
        String taux) {

    /**
     * Transformer une transaction en opération.
     */
    public static OperationView depuisTransaction(TransactionView t) {

        boolean entrant = t.incoming();

        String description = entrant
                ? "Transfert reçu"
                : t.type() == TransactionView.TransactionType.MERCHANT_PAYMENT
                    ? "Paiement marchand"
                    : "Transfert envoyé";

        return new OperationView(
                t.id(),
                t.createdAt(),
                entrant ? t.sender() : t.receiver(),
                description,
                entrant ? t.receiverCredit() : t.senderDebit(),
                entrant ? t.targetCurrency() : t.sourceCurrency(),
                entrant,
                false,
                entrant ? null : t.totalFee().add(t.taxAmount()),
                entrant ? t.getRateLabel() : null
        );
    }

    /**
     * Transformer une recharge approuvée en opération.
     */
    public static OperationView depuisRecharge(RechargeRequest r) {

        return new OperationView(
                r.getId(),
                r.getProcessedAt(),
                "Recharge du portefeuille",
                "Recharge approuvée",
                r.getAmount(),
                r.getWallet().getCurrency(),
                true,
                true,
                null,
                null
        );
    }
}
