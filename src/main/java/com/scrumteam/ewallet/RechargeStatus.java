package com.scrumteam.ewallet;

/**
 * Représente les différents états
 * d'une demande de recharge.
 */
public enum RechargeStatus {

    // La demande attend une décision de l'administrateur.
    EN_ATTENTE,

    // La demande a été acceptée et le portefeuille crédité.
    APPROUVEE,

    // La demande a été rejetée sans modification du solde.
    REFUSEE
}