package com.scrumteam.ewallet.service.calcul;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import com.scrumteam.ewallet.model.Currency;

/** Règles communes de précision et d'arrondi des montants. */
public final class MoneyUtils {

    public static final int CALCULATION_SCALE = 10;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;

    private MoneyUtils() {
        // Classe utilitaire : pas d'instance.
    }

    /**
     * Arrondit un montant selon le nombre de décimales de la devise.
     */
    public static BigDecimal arrondir(BigDecimal montant, Currency devise) {

        Objects.requireNonNull(montant, "Le montant ne peut pas être null.");
        Objects.requireNonNull(devise, "La devise ne peut pas être null.");

        return montant.setScale(
                devise.getFractionDigits(),
                ROUNDING_MODE
        );
    }

    /**
     * Arrondit une valeur intermédiaire à 10 décimales.
     */
    public static BigDecimal arrondirCalcul(BigDecimal montant) {

        Objects.requireNonNull(montant, "Le montant ne peut pas être null.");

        return montant.setScale(
                CALCULATION_SCALE,
                ROUNDING_MODE
        );
    }
}