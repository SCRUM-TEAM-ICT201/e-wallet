package com.scrumteam.ewallet;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * Accès aux utilisateurs enregistrés dans H2. JpaRepository fournit les opérations CRUD avec une clé de type Long.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    // Rechercher un utilisateur par son identifiant
    /**
     * Recherche un compte par son identifiant unique. JPQL utilise les attributs Java.
     * La requête explicite évite que Spring interprète Or comme un opérateur logique.
     * @param identifiant Email ou pseudo.
     * @return Utilisateur trouvé ou Optional.empty().
     */
    @Query("SELECT u FROM User u WHERE u.emailOrUsername = :identifiant")
    Optional<User> findByEmailOrUsername(
        @Param("identifiant") String identifiant
    );

    // Vérifier si un identifiant existe déjà
    /**
     * Vérifie si un identifiant est déjà utilisé.
     * @param identifiant Email ou pseudo à rechercher.
     * @return true si au moins un compte correspond.
     */
    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END " +
           "FROM User u WHERE u.emailOrUsername = :identifiant")
    boolean existsByEmailOrUsername(
        @Param("identifiant") String identifiant
    );
}