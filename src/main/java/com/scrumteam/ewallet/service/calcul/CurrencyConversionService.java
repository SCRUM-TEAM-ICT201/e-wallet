package com.scrumteam.ewallet.service.calcul;

import java.math.BigDecimal;
import com.scrumteam.ewallet.model.Currency;

/** Convertit un montant entre deux devises à partir d'un taux exprimé en XAF. */
public class CurrencyConversionService {

    /**
     * @param montant montant à convertir, positif ou nul
     * @param source devise de départ
     * @param cible devise d'arrivée
     * @param tauxXafParUnite nombre de XAF pour une unité de devise étrangère
     *                       (null autorisé uniquement si aucune conversion n'est requise)
     * @return montant converti, avant arrondi monétaire final
     */
    public BigDecimal convertir(BigDecimal montant, Currency source, Currency cible,
                                BigDecimal tauxXafParUnite) {
        throw new UnsupportedOperationException("À implémenter par A3");
    }
}
