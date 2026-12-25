package com.scrumteam.ewallet;

import org.springframework.security.authentication.DisabledException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;

/** Règles d'authentification et d'autorisation de l'application. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/login", "/inscription",
                    "/css/**", "/js/**", "/img/**", "/images/**", "/favicon.ico"
                ).permitAll()
                .requestMatchers("/client/**").hasRole("CLIENT")
                .requestMatchers("/merchant/**").hasRole("MERCHANT")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/h2-console/**").denyAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .failureHandler((request, response, exception) -> {
                    if (exception instanceof DisabledException) {
                        response.sendRedirect("/login?disabled");
                    } else {
                        response.sendRedirect("/login?error");
                    }
                })
                .successHandler((request, response, authentication) -> {
                    for (GrantedAuthority authority : authentication.getAuthorities()) {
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
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .sessionManagement(session -> session.sessionFixation().changeSessionId());

        // CSRF reste activé. Thymeleaf ajoute le jeton aux formulaires th:action.
        return http.build();
    }
}
