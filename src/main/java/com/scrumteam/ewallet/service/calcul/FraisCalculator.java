
package com.scrumteam.ewallet.service.calcul;

import java.math.BigDecimal;
import java.util.Objects;

import com.scrumteam.ewallet.model.Currency;

/** Calcule les frais proportionnels et fixes d'une transaction. */
public class FraisCalculator {

    private static final BigDecimal TAUX_PROPORTIONNEL =
            new BigDecimal("0.025");

    private static final BigDecimal FRAIS_FIXES_XAF =
            new BigDecimal("100");

    /**
     * Calcule les frais dans la devise du montant source.
     * tauxXafParUnite représente le nombre de XAF pour une unité
     * de devise étrangère.
     * Pour XAF, ce taux peut être null.
     */
    public Frais calculerFrais(
            BigDecimal montant,
            Currency devise,
            BigDecimal tauxXafParUnite) {

        // 1. Vérification des paramètres
        Objects.requireNonNull(montant, "Le montant ne peut pas être null.");
        Objects.requireNonNull(devise, "La devise ne peut pas être null.");

        if (montant.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Le montant ne peut pas être négatif.");
        }

        // 2. Calcul des frais proportionnels
        BigDecimal fraisProportionnels = MoneyUtils.arrondirCalcul(
                montant.multiply(TAUX_PROPORTIONNEL)
        );

        // 3. Calcul des frais fixes
        BigDecimal fraisFixes;

        if (devise == Currency.XAF) {
            fraisFixes = FRAIS_FIXES_XAF;
        } else {

            if (tauxXafParUnite == null
                    || tauxXafParUnite.compareTo(BigDecimal.ZERO) <= 0) {

                throw new IllegalArgumentException(
                        "Le taux de conversion doit être positif "
                        + "pour une devise étrangère.");
            }

            fraisFixes = FRAIS_FIXES_XAF.divide(
                    tauxXafParUnite,
                    MoneyUtils.CALCULATION_SCALE,
                    MoneyUtils.ROUNDING_MODE
            );
        }

        // 4. Calcul du total
        BigDecimal total = MoneyUtils.arrondirCalcul(
                fraisProportionnels.add(fraisFixes)
        );

        // 5. Retour des résultats
        return new Frais(fraisProportionnels, fraisFixes, total);
    }
}
