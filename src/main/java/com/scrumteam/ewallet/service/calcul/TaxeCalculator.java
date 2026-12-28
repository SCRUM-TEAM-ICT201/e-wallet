package com.scrumteam.ewallet.service.calcul;

import com.scrumteam.ewallet.Currency;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Calcule la taxe applicable aux frais de transaction.
 * Hypothèse académique configurable (19,25 % par défaut).
 */
public class TaxeCalculator {

    public static final BigDecimal TAUX_TAXE_DEFAUT = new BigDecimal("0.1925");

    private final BigDecimal tauxTaxe;

    public TaxeCalculator() {
        this(TAUX_TAXE_DEFAUT);
    }

    public TaxeCalculator(BigDecimal tauxTaxe) {
        if (tauxTaxe == null || tauxTaxe.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le taux de taxe doit être positif ou nul.");
        }
        this.tauxTaxe = tauxTaxe;
    }

    public BigDecimal getTauxTaxe() {
        return tauxTaxe;
    }

    /** Calcule la taxe sur les frais (arrondie à 2 décimales par défaut). */
    public BigDecimal calculerTaxe(BigDecimal frais) {
        if (frais == null) {
            throw new IllegalArgumentException("Les frais ne peuvent pas etre null");
        }
        if (frais.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Les frais ne peuvent pas etre negatifs : " + frais);
        }

        BigDecimal taxe = frais.multiply(tauxTaxe);
        return taxe.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calcule la taxe sur les frais et l'arrondit au nombre de décimales de la devise
     * (0 décimale pour XAF, 2 décimales pour USD/EUR, règle HALF_UP).
     */
    public BigDecimal calculerTaxe(BigDecimal frais, Currency devise) {
        Objects.requireNonNull(devise, "La devise ne peut pas être null.");
        if (frais == null) {
            throw new IllegalArgumentException("Les frais ne peuvent pas etre null");
        }
        if (frais.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Les frais ne peuvent pas etre negatifs : " + frais);
        }

        BigDecimal taxe = frais.multiply(tauxTaxe);
        return MoneyUtils.arrondir(taxe, devise);
    }
}
