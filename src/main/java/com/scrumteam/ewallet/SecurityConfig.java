
package com.scrumteam.ewallet;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuration principale de la sécurité de l'application E-Wallet.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            // Gestion des autorisations.
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/login", "/inscription",
                    "/css/**", "/js/**",
                    "/img/**", "/images/**",
                    "/favicon.ico"
                ).permitAll()

                .requestMatchers("/client/**").hasRole("CLIENT")
                .requestMatchers("/merchant/**").hasRole("MERCHANT")
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // Console H2 interdite.
                .requestMatchers("/h2-console/**").denyAll()

                // Les autres routes nécessitent une authentification.
                .anyRequest().authenticated()
            )

            // Authentification personnalisée.
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")

                // Gestion des échecs de connexion.
                .failureHandler((request, response, exception) -> {
                    if (exception instanceof DisabledException) {
                        response.sendRedirect("/login?disabled");
                    } else {
                        response.sendRedirect("/login?error");
                    }
                })

                // Redirection selon le rôle après connexion.
                .successHandler((request, response, authentication) -> {
                    for (GrantedAuthority authority :
                            authentication.getAuthorities()) {

                        String role = authority.getAuthority();

                        if ("ROLE_CLIENT".equals(role)) {
                            response.sendRedirect("/client/dashboard");
                            return;
                        }

                        if ("ROLE_MERCHANT".equals(role)) {
                            response.sendRedirect("/merchant/dashboard");
                            return;
                        }

                        if ("ROLE_ADMIN".equals(role)) {
                            response.sendRedirect("/admin/dashboard");
                            return;
                        }
                    }

                    response.sendError(403);
                })
                .permitAll()
            )

            // Gestion de la déconnexion.
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )

            // Protection contre la fixation de session.
            .sessionManagement(session ->
                session.sessionFixation().changeSessionId()
            );

        // Protection CSRF conservée.
        return http.build();
    }
}
