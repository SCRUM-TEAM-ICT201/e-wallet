
package com.scrumteam.ewallet;

/**
 * Devises prises en charge par le portefeuille numérique.
 * Cette énumération est commune à tous les squads.
 *
 * Elle définit également le nombre de décimales
 * utilisé pour les arrondis financiers.
 */
public enum Currency {

    // Franc CFA d'Afrique centrale : aucune décimale.
    XAF(0),

    // Dollar américain : deux décimales.
    USD(2),

    // Euro : deux décimales.
    EUR(2);

    // Nombre de décimales de la devise.
    private final int fractionDigits;

    /**
     * Initialise une devise avec son nombre de décimales.
     *
     * @param fractionDigits nombre de décimales
     */
    Currency(int fractionDigits) {
        this.fractionDigits = fractionDigits;
    }

    /**
     * Retourne le nombre de décimales utilisé
     * pour l'affichage et les arrondis financiers.
     *
     * @return nombre de décimales
     */
    public int getFractionDigits() {
        return fractionDigits;
    }
}
