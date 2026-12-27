package com.scrumteam.ewallet.service.calcul;

import java.math.BigDecimal;

/** Détail des frais d'une transaction, exprimés dans la devise du montant source. */
public record Frais(
        BigDecimal proportionnels,
        BigDecimal fixes,
        BigDecimal total
) {
}
