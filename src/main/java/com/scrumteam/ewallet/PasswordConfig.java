package com.scrumteam.ewallet;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configuration Spring du composant de hachage des mots de passe. BCrypt produit un hachage salé, et non un chiffrement réversible.
 */
@Configuration
public class PasswordConfig {

    /**
     * Expose un PasswordEncoder géré par Spring et injectable dans les services.
     * encode() produit le hachage ; matches() vérifie un mot de passe contre ce hachage.
     * @return Encodeur BCrypt avec les paramètres par défaut.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}