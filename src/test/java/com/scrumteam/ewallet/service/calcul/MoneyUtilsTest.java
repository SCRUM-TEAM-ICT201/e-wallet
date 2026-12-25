
package com.scrumteam.ewallet.service.calcul;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.scrumteam.ewallet.model.Currency;

import static org.junit.jupiter.api.Assertions.*;

class MoneyUtilsTest {

    @Test
    void arrondir_appliqueLeNombreDeDecimalesDeLaDeviseXaf() {

        BigDecimal montant = new BigDecimal("125.67");

        BigDecimal resultat = MoneyUtils.arrondir(montant, Currency.XAF);

        assertEquals(new BigDecimal("126"), resultat);
    }

    @Test
    void arrondir_appliqueLeNombreDeDecimalesDeLaDeviseUsd() {

        BigDecimal montant = new BigDecimal("125.678");

        BigDecimal resultat = MoneyUtils.arrondir(montant, Currency.USD);

        assertEquals(new BigDecimal("125.68"), resultat);
    }

    @Test
    void arrondir_appliqueLeNombreDeDecimalesDeLaDeviseEur() {

        BigDecimal montant = new BigDecimal("125.678");

        BigDecimal resultat = MoneyUtils.arrondir(montant, Currency.EUR);

        assertEquals(new BigDecimal("125.68"), resultat);
    }

    @Test
    void arrondirCalcul_conserveDixDecimales() {

        BigDecimal montant = new BigDecimal("1.123456789012");

        BigDecimal resultat = MoneyUtils.arrondirCalcul(montant);

        assertEquals(new BigDecimal("1.1234567890"), resultat);
    }

    @Test
    void arrondir_refuseUnMontantNull() {

        assertThrows(
                NullPointerException.class,
                () -> MoneyUtils.arrondir(null, Currency.USD)
        );
    }

    @Test
    void arrondir_refuseUneDeviseNull() {

        assertThrows(
                NullPointerException.class,
                () -> MoneyUtils.arrondir(new BigDecimal("100"), null)
        );
    }

    @Test
    void arrondirCalcul_refuseUnMontantNull() {

        assertThrows(
                NullPointerException.class,
                () -> MoneyUtils.arrondirCalcul(null)
        );
    }
}
