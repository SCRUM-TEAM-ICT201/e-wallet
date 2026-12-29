package com.scrumteam.ewallet;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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


    /**
     * Récupère uniquement l'identifiant d'un portefeuille,
     * sans charger son solde dans le contexte JPA.
     */
    @Query("""
        SELECT w.id FROM Wallet w
        WHERE w.user.id = :userId
        AND w.currency = :currency
        """)
    Optional<Long> findWalletId(
            @Param("userId") Long userId,
            @Param("currency") Currency currency
    );
}