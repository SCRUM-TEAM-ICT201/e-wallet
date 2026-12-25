package com.scrumteam.ewallet;

import org.springframework.stereotype.Service;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/**
 * Service permettant à Spring Security de retrouver
 * les utilisateurs enregistrés dans notre base H2.
 *
 * Cette classe fait le lien entre notre entité User
 * et le système d'authentification de Spring Security.
 */
@Service
public class CustomUserDetailsService
        implements UserDetailsService {

    // Repository permettant de rechercher les utilisateurs.
    private final UserRepository userRepository;

    /**
     * Injection du repository par le constructeur.
     *
     * @param userRepository Repository des utilisateurs.
     */
    public CustomUserDetailsService(
            UserRepository userRepository) {

        this.userRepository = userRepository;
    }

    /**
     * Recherche un utilisateur lors de sa connexion.
     *
     * Cette méthode est automatiquement appelée
     * par Spring Security pendant l'authentification.
     *
     * @param username Email ou nom d'utilisateur saisi.
     * @return Les informations nécessaires à Spring Security.
     * @throws UsernameNotFoundException si le compte
     *         n'existe pas dans la base de données.
     */
    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        // Recherche de l'utilisateur dans la base H2.
        User user = userRepository
            .findByEmailOrUsername(username.trim())
            .orElseThrow(() -> new UsernameNotFoundException(
                "Utilisateur introuvable"
            ));

        // Transformation de notre entité User en un objet
        // compréhensible par Spring Security.
        return org.springframework.security.core.userdetails.User
            .withUsername(user.getEmailOrUsername())

            // Mot de passe déjà haché avec BCrypt.
            .password(user.getPasswordHash())

            // Attribution du rôle de l'utilisateur.
            .roles(user.getRole().name())

            // Désactivation de la connexion si le compte
            // n'a pas le statut ACTIVE.
            .disabled(user.getStatus() != UserStatus.ACTIVE)

            // Construction de l'objet UserDetails.
            .build();
    }
}