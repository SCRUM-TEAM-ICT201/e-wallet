package com.scrumteam.ewallet;

/**
 * Rôles reconnus par le système. Les autorisations seront définies dans Spring Security.
 */
public enum Role {
    // Client du portefeuille numérique.
    CLIENT,
    // Commerçant.
    MERCHANT,
    // Administrateur du système.
    ADMIN
}