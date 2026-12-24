package com.scrumteam.ewallet;

/**
 * États possibles d’un compte utilisateur.
 */
public enum UserStatus {
    // Compte actif, éligible à la connexion.
    ACTIVE,
    // Compte désactivé ; la sécurité devra refuser sa connexion.
    INACTIVE
}
