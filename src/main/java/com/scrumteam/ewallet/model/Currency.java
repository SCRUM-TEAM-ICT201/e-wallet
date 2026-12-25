package com.scrumteam.ewallet.model;

/** Devises prises en charge par E-Wallet. */
public enum Currency {
    XAF(0),
    USD(2),
    EUR(2);

    private final int fractionDigits;

    Currency(int fractionDigits) {
        this.fractionDigits = fractionDigits;
    }

    /** Nombre de décimales retenu pour l'affichage/arrondi final. */
    public int getFractionDigits() {
        return fractionDigits;
    }
}
