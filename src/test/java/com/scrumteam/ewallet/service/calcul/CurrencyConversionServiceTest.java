package com.scrumteam.ewallet.service.calcul;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import static org.junit.jupiter.api.Assertions.*;

@Disabled("Squelette : à activer après implémentation par le membre responsable")
class CurrencyConversionServiceTest {

    @Test
    void convertir_cinqUsdEnXaf_doitDonner3000() {
        // A3 : taux fourni = 600 XAF pour 1 USD.
        fail("Test à compléter par A3");
    }

    @Test
    void convertir_dixMilleXafEnUsd_doitDonnerValeurAvantArrondi() {
        // A3 : 10000 / 600 = 16,6666666667 à l'échelle 10.
        fail("Test à compléter par A3");
    }

    @Test
    void convertir_refuseUnTauxNulPourUneDeviseEtrangere() {
        fail("Test à compléter par A3");
    }
}
