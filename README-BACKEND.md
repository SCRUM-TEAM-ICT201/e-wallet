# E-Wallet — Documentation backend

**ICT201 — Université de Yaoundé I — 2026-2027**  
**Sprint 1 — Squad B : utilisateurs, portefeuilles et authentification**

## 1. Objectif

Mettre à disposition des autres squads les fondations du portefeuille numérique multi-devises : gestion des utilisateurs, création des portefeuilles, authentification, autorisations et consultation des soldes.

## 2. Technologies et prérequis

- Java 21, Spring Boot 4.2.1, Maven Wrapper.
- Spring Data JPA, Hibernate, H2, Spring Security, BCrypt.
- Thymeleaf pour l'intégration des interfaces, JUnit et Spring Security Test.
- Git et un terminal ouvert à la racine du dépôt.

Vérifier Java : `java -version`.

## 3. Démarrage

Sous Windows (PowerShell) :

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Sous Linux/macOS :

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Ouvrir `http://localhost:8080/login` dans le navigateur. Le profil `demo` crée les comptes manquants sans réinitialiser les comptes déjà présents. Sans ce profil, aucun nouveau compte de démonstration n'est créé.

## 4. Organisation du code

Package : `com.scrumteam.ewallet`, sous `src/main/java/com/scrumteam/ewallet/`.

| Classe | Responsabilité |
|---|---|
| EWalletApplication | Point d'entrée Spring Boot |
| User | Entité utilisateur |
| Wallet | Entité portefeuille |
| Role | CLIENT, MERCHANT, ADMIN |
| Currency | XAF, USD, EUR |
| UserStatus | ACTIVE, INACTIVE |
| UserRepository | Accès aux utilisateurs |
| WalletRepository | Accès aux portefeuilles |
| UserService | Gestion métier des utilisateurs |
| WalletService | Initialisation et consultation des portefeuilles |
| PasswordConfig | Bean PasswordEncoder BCrypt |
| CustomUserDetailsService | Chargement des comptes pour Spring Security |
| SecurityConfig | Autorisations, connexion, redirection et déconnexion |
| ClientController | Tableau de bord client |
| MerchantController | Tableau de bord marchand |
| AdminController | Tableau de bord administrateur |
| DataInitializer | Données de démonstration (profil demo) |

## 5. Modèle de données

### USERS

| Champ Java | Type / contrainte |
|---|---|
| id | Long, clé primaire générée |
| fullName | String, nom complet |
| emailOrUsername | String, identifiant unique |
| passwordHash | String, mot de passe haché |
| role | Role |
| status | UserStatus, ACTIVE par défaut |
| createdAt | Date de création |

### WALLETS

| Champ Java | Type / contrainte |
|---|---|
| id | Long, clé primaire générée |
| user | User, relation ManyToOne |
| currency | Currency |
| balance | BigDecimal, précision 19, échelle 2, non négatif |

Un utilisateur possède trois portefeuilles, un par devise. La paire `(user_id, currency)` est unique. Les soldes sont initialisés à zéro lors de la création normale d'un utilisateur.

La base de développement prévue est `jdbc:h2:file:./data/ewallet`, utilisateur `sa`, mot de passe vide en local. Le dossier `data/` ne doit pas être versionné. La console H2 est bloquée par la configuration de sécurité actuelle.

## 6. Services utilisables par les autres squads

### UserService

| Méthode | Résultat |
|---|---|
| `creerUtilisateur(String fullName, String identifiant, String password, Role role)` | User créé, mot de passe haché, trois portefeuilles initialisés |
| `getUtilisateur(Long id)` | User correspondant |
| `rechercherParIdentifiant(String identifiant)` | Optional<User> |
| `identifiantExiste(String identifiant)` | boolean |
| `getTousLesUtilisateurs()` | List<User> |

Ne jamais exposer directement l'entité User dans une réponse JSON : elle contient le hash du mot de passe. Ne jamais laisser un formulaire public choisir librement le rôle ADMIN ou MERCHANT.

### WalletService

| Méthode | Résultat |
|---|---|
| `initialiserPortefeuilles(User user)` | Crée les portefeuilles manquants |
| `getPortefeuilles(Long userId)` | List<Wallet> |
| `getSoldes(Long userId)` | Map<Currency, BigDecimal> |
| `getSolde(Long userId, Currency currency)` | BigDecimal |

Exemple d'utilisation dans un service Spring disposant de WalletService injecté :

```java
// Récupérer le solde XAF d'un utilisateur autorisé
BigDecimal solde = walletService.getSolde(userId, Currency.XAF);
```

Utiliser BigDecimal pour les montants. Les opérations de débit, crédit, transfert et conversion ne font pas partie de cette interface du Sprint 1. Elles devront respecter les transactions et les règles de concurrence lors de leur intégration.

## 7. Authentification et routes

| Méthode HTTP | Route | Accès |
|---|---|---|
| GET | /login | Public |
| POST | /login | Public, formulaire avec CSRF |
| GET | /client/dashboard | CLIENT |
| GET | /merchant/dashboard | MERCHANT |
| GET | /admin/dashboard | ADMIN |
| POST | /logout | Déconnexion avec CSRF |

Les identifiants sont transmis avec les champs `username` et `password`. Spring Security vérifie le hash BCrypt, refuse les comptes inactifs et redirige vers le tableau de bord du rôle. Un utilisateur connecté qui accède à une route d'un autre rôle reçoit normalement HTTP 403. Un utilisateur non connecté est redirigé vers la connexion pour les routes protégées.

Les préfixes `/client/**`, `/merchant/**`, `/admin/**` sont protégés par rôle. Les ressources `/css/**`, `/js/**`, `/images/**` sont publiques. Les autres routes nécessitent une authentification, sauf configuration explicite contraire.

## 8. Comptes de démonstration

Uniquement pour le développement local. Ne jamais utiliser ces identifiants en production.

| Identifiant | Mot de passe | Rôle | Statut | Solde initial particulier |
|---|---|---|---|---|
| amina | Amina@2026 | CLIENT | ACTIVE | 250 000 XAF |
| daniel | Daniel@2026 | CLIENT | ACTIVE | 1 250 USD |
| marchand | Marchand@2026 | MERCHANT | ACTIVE | Aucun |
| admin | Admin@2026 | ADMIN | ACTIVE | Aucun |
| inactif | Inactif@2026 | CLIENT | INACTIVE | Aucun |

Sur une base neuve, cinq utilisateurs et quinze portefeuilles sont attendus. Les comptes persistent dans la base locale même après désactivation du profil demo.

## 9. Intégration des interfaces (Squad D)

Les contrôleurs actuels renvoient du JSON pour faciliter les tests du backend. Coordonner leur évolution vers `@Controller` et des vues Thymeleaf, sans créer de routes concurrentes.

Les tableaux de bord client et marchand fournissent notamment `id`, `fullName`, `role`, `soldes` et `message`. Le tableau administrateur fournit le nom, le rôle et les statistiques d'utilisateurs (`totalUtilisateurs`, `nombreClients`, `nombreMarchands`, `nombreAdmins`, `nombreActifs`, `nombreInactifs`).

Pour une page de connexion personnalisée, prévoir un template et une route GET `/login`, puis configurer `formLogin().loginPage("/login")` avec la syntaxe lambda appropriée. Conserver les redirections par rôle et le traitement POST de Spring Security.

Exemple de formulaire Thymeleaf :

```html
<form th:action="@{/login}" method="post">
    <input name="username" type="text" required>
    <input name="password" type="password" required>
    <button type="submit">Connexion</button>
</form>
<form th:action="@{/logout}" method="post">
    <button type="submit">Déconnexion</button>
</form>
```

Avec l'intégration Spring MVC/Thymeleaf, vérifier que le jeton CSRF est ajouté aux formulaires POST. Ne pas désactiver CSRF pour contourner une erreur. Identifier l'utilisateur courant via Principal ou le contexte de sécurité, jamais via un identifiant arbitraire fourni par le navigateur.

## 10. Tests et compilation

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd package
```

Résultats constatés le 24 décembre 2026 :

| Classe | Tests réussis |
|---|---:|
| WalletTest | 7 |
| UserServiceTest | 8 |
| AuthenticationTest | 6 |
| SecurityConfigTest | 12 |
| EWalletApplicationTests | 1 |
| Total | 34 |

Aucun échec, aucune erreur, aucun test ignoré. Les tests Spring utilisent des bases H2 en mémoire. La configuration globale de test doit rester séparée de celle de développement, dans `src/test/resources/application.properties`.

JAR généré : `target/e-wallet-0.0.1-SNAPSHOT.jar`.

```powershell
java -jar target/e-wallet-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
```

## 11. Collaboration Git

Branche de travail : `feature/US-user-management`. Vérifier `git status` et les différences avant de préparer les commits. Ne pas versionner les bases locales, les fichiers compilés de `target/` ou des secrets réels. Publier la branche et ouvrir une Pull Request vers la branche d'intégration convenue avec le groupe (main si c'est la convention retenue).

## 12. Limites et points d'intégration

- Les tableaux de bord JSON sont provisoires ; l'intégration graphique reste à effectuer.
- Les taux de change, paiements et transferts ne sont pas implémentés par ce module.
- Les 34 tests réussis ne constituent pas une mesure de couverture exhaustive ni un audit de sécurité.
- Les avertissements Mockito et open-in-view restent à traiter selon les conventions du groupe.
- H2 et les comptes de démonstration sont réservés au développement ; une configuration de production distincte est nécessaire.
