package com.scrumteam.ewallet.service.calcul;

import java.math.BigDecimal;
import com.scrumteam.ewallet.model.Currency;

/** Calcule les frais proportionnels et fixes d'une transaction. */
public class FraisCalculator {

    private static final BigDecimal TAUX_PROPORTIONNEL = new BigDecimal("0.025");
    private static final BigDecimal FRAIS_FIXES_XAF = new BigDecimal("100");

    /**
     * Calcule les frais dans la devise du montant source.
     * tauxXafParUnite représente le nombre de XAF pour une unité de devise étrangère.
     * Pour XAF, ce taux peut être null.
     */
    public Frais calculerFrais(BigDecimal montant, Currency devise, BigDecimal tauxXafParUnite) {
        throw new UnsupportedOperationException("À implémenter par A1");
    }
}
