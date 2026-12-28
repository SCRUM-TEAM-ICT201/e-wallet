package com.scrumteam.ewallet.service.calcul;

import com.scrumteam.ewallet.Currency;
import java.math.BigDecimal;
import java.util.Objects;

/** Convertit un montant entre deux devises en conservant la précision interne. */
public class CurrencyConversionService {

    /**
     * Convertit à l'aide du taux exprimé en XAF pour une unité étrangère.
     *
     * @param montant montant à convertir, positif ou nul
     * @param source devise de départ
     * @param cible devise d'arrivée
     * @param tauxXafParUnite nombre de XAF pour une unité de devise étrangère
     *                       (null autorisé uniquement si source == cible)
     * @return montant converti à l'échelle de calcul interne (10 décimales)
     */
    public BigDecimal convertir(BigDecimal montant, Currency source, Currency cible,
                                BigDecimal tauxXafParUnite) {
        Objects.requireNonNull(montant, "Le montant ne peut pas être null.");
        Objects.requireNonNull(source, "La devise source ne peut pas être null.");
        Objects.requireNonNull(cible, "La devise cible ne peut pas être null.");

        if (montant.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le montant ne peut pas être négatif.");
        }

        if (source == cible) {
            return MoneyUtils.arrondirCalcul(montant);
        }

        if (tauxXafParUnite == null || tauxXafParUnite.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Le taux de conversion doit être positif pour une devise étrangère.");
        }

        if (source == Currency.XAF) {
            return montant.divide(
                    tauxXafParUnite,
                    MoneyUtils.CALCULATION_SCALE,
                    MoneyUtils.ROUNDING_MODE
            );
        }

        return MoneyUtils.arrondirCalcul(montant.multiply(tauxXafParUnite));
    }

    /**
     * Convertit à l'aide d'un taux direct (1 source = tauxDirect cible).
     */
    public BigDecimal convertirAvecTauxDirect(BigDecimal montant, Currency source, Currency cible,
                                              BigDecimal tauxDirect) {
        Objects.requireNonNull(montant, "Le montant ne peut pas être null.");
        Objects.requireNonNull(source, "La devise source ne peut pas être null.");
        Objects.requireNonNull(cible, "La devise cible ne peut pas être null.");

        if (montant.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le montant ne peut pas être négatif.");
        }

        if (source == cible) {
            return MoneyUtils.arrondirCalcul(montant);
        }

        if (tauxDirect == null || tauxDirect.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Le taux de conversion doit être positif.");
        }

        return MoneyUtils.arrondirCalcul(montant.multiply(tauxDirect));
    }
}
