package com.scrumteam.ewallet;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements CommandLineRunner {

    private final UserService userService;

    public AdminBootstrap(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void run(String... args) {

        String nom = System.getenv("EWALLET_ADMIN_NAME");
        String identifiant = System.getenv("EWALLET_ADMIN_USERNAME");
        String motDePasse = System.getenv("EWALLET_ADMIN_PASSWORD");

        // Aucun identifiant fourni : ne rien faire.
        if (nom == null && identifiant == null && motDePasse == null) {
            return;
        }

        // Vérifier que les trois informations sont présentes.
        if (nom == null || identifiant == null || motDePasse == null
                || nom.isBlank() || identifiant.isBlank() || motDePasse.isBlank()) {
            throw new IllegalStateException(
                "Informations incomplètes pour créer le compte ADMIN."
            );
        }

        // Vérifier si le compte existe déjà.
        var utilisateurExistant =
            userService.rechercherParIdentifiant(identifiant);

        if (utilisateurExistant.isPresent()) {

            if (utilisateurExistant.get().getRole() == Role.ADMIN) {
                System.out.println("Le compte ADMIN existe déjà.");
                return;
            }

            throw new IllegalStateException(
                "Cet identifiant appartient déjà à un autre type de compte."
            );
        }

        // Créer le compte administrateur.
        userService.creerUtilisateur(
            nom,
            identifiant,
            motDePasse,
            Role.ADMIN
        );

        System.out.println("Premier compte ADMIN créé avec succès.");
    }
}