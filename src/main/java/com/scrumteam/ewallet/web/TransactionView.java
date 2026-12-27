package com.scrumteam.ewallet.web;

import com.scrumteam.ewallet.Currency;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Transaction telle qu'elle est affichée (historique, reçu, paiements marchand).
 * Les champs suivent la table "transactions" de la fiche de TP (section 7).
 * Le backend remplit cette vue à partir de son entité ; les pages ne calculent rien.
 *
 * exchangeRateUsed : 1 devise étrangère = n XAF si le XAF intervient,
 * sinon 1 devise source = n devise cible. Null si les deux devises sont identiques.
 * commissionRate et commissionAmount : null hors paiement marchand.
 * incoming : vrai si l'utilisateur connecté est le destinataire.
 * taxRate et commissionRate sont en pourcentage (19.25 pour 19,25 %).
 */
public record TransactionView(
        Long id,
        LocalDateTime createdAt,
        TransactionType type,
        String sender,
        String receiver,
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
        boolean incoming) {

    public enum TransactionType { TRANSFER, MERCHANT_PAYMENT }

    /** Forme "is" nécessaire aux gabarits Thymeleaf. */
    public boolean isIncoming() {
        return incoming;
    }

    /** Exemple : "1 USD = 600 XAF". */
    public String getRateLabel() {
        if (sourceCurrency == targetCurrency || exchangeRateUsed == null) {
            return "Aucune conversion";
        }
        boolean depuisXaf = sourceCurrency == Currency.XAF;
        return "1 " + (depuisXaf ? targetCurrency : sourceCurrency)
                + " = " + exchangeRateUsed.stripTrailingZeros().toPlainString().replace('.', ',')
                + " " + (depuisXaf ? sourceCurrency : targetCurrency);
    }
}
