package com.scrumteam.ewallet;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Gère l'accès aux demandes de recharge
 * enregistrées dans la base de données.
 */
public interface RechargeRequestRepository
        extends JpaRepository<RechargeRequest, Long> {

    /**
     * Récupère les demandes d'un client,
     * de la plus récente à la plus ancienne.
     */
    List<RechargeRequest>
        findByWallet_User_IdOrderByCreatedAtDesc(Long userId);

    /**
     * Récupère les demandes selon leur statut.
     * Utilisé notamment dans l'espace administrateur.
     */
    List<RechargeRequest>
        findByStatusOrderByCreatedAtDesc(RechargeStatus status);

    /**
     * Récupère toutes les demandes de recharge.
     */
    List<RechargeRequest> findAllByOrderByCreatedAtDesc();

    /**
     * Récupère et verrouille une demande pendant
     * son traitement par un administrateur.
     *
     * Empêche deux traitements simultanés
     * de la même demande.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT r FROM RechargeRequest r
        WHERE r.id = :id
        """)
    Optional<RechargeRequest> findByIdForUpdate(
        @Param("id") Long id
    );

    /**
     * Vérifie si le portefeuille possède déjà
     * une demande avec le statut indiqué.
     */
    boolean existsByWallet_IdAndStatus(
        Long walletId,
        RechargeStatus status
    );
}