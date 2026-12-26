package com.scrumteam.ewallet;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

/**
 * Accès aux portefeuilles. Spring Data JPA génère automatiquement les requêtes à partir des noms de méthodes.
 */
@Repository
public interface WalletRepository extends JpaRepository<Wallet, Long> {

    /**
     * Récupère les portefeuilles associés à un utilisateur.
     * @param userId Identifiant du propriétaire.
     * @return Liste des portefeuilles, éventuellement vide.
     */
    List<Wallet> findByUserId(Long userId);

    /**
     * Recherche un portefeuille précis.
     * @param userId Identifiant du propriétaire.
     * @param currency Devise recherchée.
     * @return Portefeuille trouvé ou Optional.empty().
     */
    Optional<Wallet> findByUserIdAndCurrency(
        Long userId, Currency currency
    );

    /**
     * Vérifie si un portefeuille existe pour cette paire utilisateur/devise.
     * @param userId Identifiant du propriétaire.
     * @param currency Devise recherchée.
     * @return true si le portefeuille existe.
     */
    boolean existsByUserIdAndCurrency(
        Long userId, Currency currency
    );

    /**
     * Verrouille un portefeuille pendant une opération
     * modifiant son solde.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id = :id")
    Optional<Wallet> findByIdForUpdate(@Param("id") Long id);

    // Calculer le solde total pour une devise.
    @Query("""
        SELECT COALESCE(SUM(w.balance), 0)
        FROM Wallet w
        WHERE w.currency = :currency
        """)
    java.math.BigDecimal calculerSoldeTotalParDevise(
        @Param("currency") Currency currency
    );
}