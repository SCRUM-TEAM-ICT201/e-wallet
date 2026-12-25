package com.scrumteam.ewallet;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitaires de l'entité Wallet.
 *
 * Cette classe vérifie les règles de gestion
 * concernant les soldes des portefeuilles.
 */
class WalletTest {

    /**
     * Vérifie qu'un nouveau portefeuille possède
     * un solde initial égal à zéro.
     */
    @Test
    void testSoldeInitial() {

        Wallet wallet = new Wallet();

        assertEquals(BigDecimal.ZERO, wallet.getBalance());
    }

    /**
     * Vérifie qu'un montant positif est accepté.
     */
    @Test
    void testSoldePositif() {

        Wallet wallet = new Wallet();

        wallet.setBalance(new BigDecimal("250000.00"));

        assertEquals(
            new BigDecimal("250000.00"),
            wallet.getBalance()
        );
    }

    /**
     * Vérifie qu'un solde égal à zéro est accepté.
     */
    @Test
    void testSoldeZero() {

        Wallet wallet = new Wallet();

        wallet.setBalance(BigDecimal.ZERO);

        assertEquals(BigDecimal.ZERO, wallet.getBalance());
    }

    /**
     * Vérifie qu'un solde négatif est interdit.
     */
    @Test
    void testSoldeNegatif() {

        Wallet wallet = new Wallet();

        assertThrows(
            IllegalArgumentException.class,
            () -> wallet.setBalance(new BigDecimal("-500"))
        );
    }

    /**
     * Vérifie qu'un solde null est interdit.
     */
    @Test
    void testSoldeNull() {

        Wallet wallet = new Wallet();

        assertThrows(
            IllegalArgumentException.class,
            () -> wallet.setBalance(null)
        );
    }

    /**
     * Vérifie que le constructeur initialise
     * correctement les attributs du portefeuille.
     */
    @Test
    void testConstructeurWallet() {

        User user = new User();

        Wallet wallet = new Wallet(
            user,
            Currency.USD,
            new BigDecimal("1250.00")
        );

        assertEquals(user, wallet.getUser());

        assertEquals(Currency.USD, wallet.getCurrency());

        assertEquals(
            new BigDecimal("1250.00"),
            wallet.getBalance()
        );
    }

    /**
     * Vérifie qu'une modification invalide
     * ne détruit pas le solde précédent.
     */
    @Test
    void testConservationDuSolde() {

        Wallet wallet = new Wallet();

        wallet.setBalance(new BigDecimal("10000"));

        assertThrows(
            IllegalArgumentException.class,
            () -> wallet.setBalance(new BigDecimal("-100"))
        );

        assertEquals(
            new BigDecimal("10000"),
            wallet.getBalance()
        );
    }
}