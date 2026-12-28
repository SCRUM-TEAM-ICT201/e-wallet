package com.scrumteam.ewallet.service.calcul;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class TaxeCalculatorTest {

    private final TaxeCalculator calculator = new TaxeCalculator();

    @Test
    void calculerTaxe_sur350_doitDonner67375AvantArrondi() {
        // A2 : 350 * 19,25 % = 67,375 brut -> 67,38 après arrondi HALF_UP
        BigDecimal resultat = calculator.calculerTaxe(new BigDecimal("350"));
        assertEquals(new BigDecimal("67.38"), resultat);
    }

    @Test
    void calculerTaxe_sur350EnXaf_doitDonner67SansDecimale() {
        // Règle projet : XAF sans décimale, arrondi HALF_UP (67,375 -> 67)
        BigDecimal resultat = calculator.calculerTaxe(new BigDecimal("350"), com.scrumteam.ewallet.Currency.XAF);
        assertEquals(new BigDecimal("67"), resultat);
    }

    @Test
    void calculerTaxe_refuseUnMontantNegatif() {
        assertThrows(IllegalArgumentException.class,
            () -> calculator.calculerTaxe(new BigDecimal("-100")));
    }

    @Test
    void calculerTaxe_fraisZero_doitDonnerZero() {
        BigDecimal resultat = calculator.calculerTaxe(BigDecimal.ZERO);
        assertEquals(new BigDecimal("0.00"), resultat);
    }

    @Test
    void calculerTaxe_fraisNull_doitEchouer() {
        assertThrows(IllegalArgumentException.class,
            () -> calculator.calculerTaxe(null));
    }
}

