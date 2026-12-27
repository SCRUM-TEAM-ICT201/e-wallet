package com.scrumteam.ewallet.service.calcul;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Calcule la taxe applicable aux frais de transaction. */
public class TaxeCalculator {

    private static final BigDecimal TAUX_TAXE = new BigDecimal("0.1925");

    /** Calcule la taxe sur les frais (et non sur le montant principal). */
    public BigDecimal calculerTaxe(BigDecimal frais) {
        if (frais == null) {
            throw new IllegalArgumentException("Les frais ne peuvent pas etre null");
        }
        if (frais.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Les frais ne peuvent pas etre negatifs : " + frais);
        }

        BigDecimal taxe = frais.multiply(TAUX_TAXE);

        return taxe.setScale(2, RoundingMode.HALF_UP);
    }
}
