package com.scrumteam.ewallet.web;

import org.springframework.ui.Model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * PROVISOIRE : taux et paramètres de calcul affichés par les pages.
 * TODO backend : lire les valeurs configurées (FR-02, FR-04, FR-05, FR-08).
 */
public final class TransferSettings {

    private TransferSettings() {
    }

    /** Nombre de XAF pour une unité de la devise. */
    public static Map<String, BigDecimal> ratesInXaf() {
        Map<String, BigDecimal> taux = new LinkedHashMap<>();
        taux.put("USD", new BigDecimal("600"));
        taux.put("EUR", new BigDecimal("650"));
        return taux;
    }

    public static void addTo(Model model) {
        model.addAttribute("taux", ratesInXaf());
        model.addAttribute("pctFrais", new BigDecimal("2.5"));
        model.addAttribute("fraisFixeXaf", new BigDecimal("100"));
        model.addAttribute("pctTaxe", new BigDecimal("19.25"));
        model.addAttribute("pctCommission", new BigDecimal("1"));
    }
}
