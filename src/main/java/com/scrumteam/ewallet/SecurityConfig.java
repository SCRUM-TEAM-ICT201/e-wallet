package com.scrumteam.ewallet;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.GrantedAuthority;

/**
 * Configuration principale de la sécurité de l'E-Wallet.
 *
 * Cette classe définit les autorisations d'accès,
 * les redirections après connexion et les règles
 * de gestion des sessions et de déconnexion.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Configure les règles de sécurité HTTP.
     *
     * @param http Objet permettant de configurer Spring Security.
     * @return La chaîne de filtres de sécurité.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http

            // Configuration des autorisations d'accès.
            .authorizeHttpRequests(auth -> auth

                // Pages et ressources accessibles sans connexion.
                .requestMatchers(
                    "/login",
                    "/css/**",
                    "/js/**",
                    "/images/**"
                ).permitAll()

                // Routes réservées aux clients.
                .requestMatchers("/client/**")
                .hasRole("CLIENT")

                // Routes réservées aux marchands.
                .requestMatchers("/merchant/**")
                .hasRole("MERCHANT")

                // Routes réservées aux administrateurs.
                .requestMatchers("/admin/**")
                .hasRole("ADMIN")

                // La console H2 reste bloquée par défaut.
                .requestMatchers("/h2-console/**")
                .denyAll()

                // Toute autre route nécessite une connexion.
                .anyRequest().authenticated()
            )

            // Configuration de l'authentification par formulaire.
            .formLogin(form -> form

                // Redirection après une connexion réussie.
                .successHandler(
                    (request, response, authentication) -> {

                        // Parcours des rôles de l'utilisateur.
                        for (GrantedAuthority authority :
                                authentication.getAuthorities()) {

                            String role = authority.getAuthority();

                            // Redirection du client.
                            if (role.equals("ROLE_CLIENT")) {
                                response.sendRedirect(
                                    "/client/dashboard"
                                );
                                return;
                            }

                            // Redirection du marchand.
                            if (role.equals("ROLE_MERCHANT")) {
                                response.sendRedirect(
                                    "/merchant/dashboard"
                                );
                                return;
                            }

                            // Redirection de l'administrateur.
                            if (role.equals("ROLE_ADMIN")) {
                                response.sendRedirect(
                                    "/admin/dashboard"
                                );
                                return;
                            }
                        }

                        // Aucun rôle reconnu : accès interdit.
                        response.sendError(403);
                    }
                )

                // Autorise l'accès au formulaire de connexion.
                .permitAll()
            )

            // Configuration de la déconnexion.
            .logout(logout -> logout

                // Adresse utilisée pour se déconnecter.
                .logoutUrl("/logout")

                // Redirection après la déconnexion.
                .logoutSuccessUrl("/login?logout")

                // Destruction de la session HTTP.
                .invalidateHttpSession(true)

                // Suppression des informations d'authentification.
                .clearAuthentication(true)

                // Suppression du cookie de session.
                .deleteCookies("JSESSIONID")

                .permitAll()
            )

            // Protection contre la fixation de session.
            .sessionManagement(session -> session
                .sessionFixation().changeSessionId()
            );

        // La protection CSRF reste activée par défaut.

        // Construction de la configuration de sécurité.
        return http.build();
    }
}