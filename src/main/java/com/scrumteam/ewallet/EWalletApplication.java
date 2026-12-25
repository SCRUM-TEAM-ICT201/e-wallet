package com.scrumteam.ewallet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d’entrée de MAGWALLET. Lance Spring Boot et initialise ses composants.
 */
@SpringBootApplication
public class EWalletApplication {

	// Point d’entrée Java : démarre le contexte Spring et le serveur embarqué.
	public static void main(String[] args) {
		SpringApplication.run(EWalletApplication.class, args);
	}

}
