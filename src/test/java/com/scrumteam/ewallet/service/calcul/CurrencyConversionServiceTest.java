package com.scrumteam.ewallet.service.calcul;

import com.scrumteam.ewallet.Currency;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class CurrencyConversionServiceTest {

    private final CurrencyConversionService service = new CurrencyConversionService();

    @Test
    void convertir_cinqUsdEnXaf_doitDonner3000() {
        BigDecimal resultat = service.convertir(
                new BigDecimal("5"), Currency.USD, Currency.XAF, new BigDecimal("600"));
        assertEquals(0, new BigDecimal("3000").compareTo(resultat));
    }

    @Test
    void convertir_dixMilleXafEnUsd_doitDonnerValeurAvantArrondi() {
        BigDecimal resultat = service.convertir(
                new BigDecimal("10000"), Currency.XAF, Currency.USD, new BigDecimal("600"));
        assertEquals(new BigDecimal("16.6666666667"), resultat);
        assertEquals(new BigDecimal("16.67"), MoneyUtils.arrondir(resultat, Currency.USD));
    }

    @Test
    void convertir_refuseUnTauxNulPourUneDeviseEtrangere() {
        assertThrows(IllegalArgumentException.class,
                () -> service.convertir(new BigDecimal("100"), Currency.XAF, Currency.USD, null));
    }
}
