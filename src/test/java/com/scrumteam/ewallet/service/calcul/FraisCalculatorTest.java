
package com.scrumteam.ewallet.service.calcul;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.scrumteam.ewallet.model.Currency;

import static org.junit.jupiter.api.Assertions.*;

class FraisCalculatorTest {

    private final FraisCalculator calculator = new FraisCalculator();

    @Test
    void calculerFrais_sur10000Xaf_doitDonner350Xaf() {
        Frais resultat = calculator.calculerFrais(
                new BigDecimal("10000"),
                Currency.XAF,
                null
        );

        assertEquals(new BigDecimal("250.0000000000"),
                resultat.proportionnels());
        assertEquals(new BigDecimal("100"), resultat.fixes());
        assertEquals(new BigDecimal("350.0000000000"), resultat.total());
    }

    @Test
    void calculerFrais_refuseUnMontantNegatif() {
        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculerFrais(
                        new BigDecimal("-1000"), Currency.XAF, null
                )
        );
    }

    @Test
    void calculerFrais_convertitLesFraisFixesEnUsd() {
        Frais resultat = calculator.calculerFrais(
                new BigDecimal("10000"),
                Currency.USD,
                new BigDecimal("600")
        );

        assertEquals(new BigDecimal("250.0000000000"),
                resultat.proportionnels());
        assertEquals(new BigDecimal("0.1666666667"), resultat.fixes());
        assertEquals(new BigDecimal("250.1666666667"), resultat.total());
    }

    @Test
    void calculerFrais_refuseUnTauxNulPourUsd() {
        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculerFrais(
                        new BigDecimal("10000"), Currency.USD, BigDecimal.ZERO
                )
        );
    }

    @Test
    void calculerFrais_refuseUnMontantNull() {
        assertThrows(NullPointerException.class, () ->
                calculator.calculerFrais(null, Currency.XAF, null)
        );
    }

    @Test
    void calculerFrais_refuseUneDeviseNull() {
        assertThrows(NullPointerException.class, () ->
                calculator.calculerFrais(
                        new BigDecimal("10000"), null, null
                )
        );
    }

    @Test
    void calculerFrais_refuseUnTauxNegatif() {
        assertThrows(IllegalArgumentException.class, () ->
                calculator.calculerFrais(
                        new BigDecimal("10000"),
                        Currency.USD,
                        new BigDecimal("-600")
                )
        );
    }
}
