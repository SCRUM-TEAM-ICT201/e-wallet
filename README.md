# E-Wallet — Portefeuille Numérique Multi-Devises et Conversion de Change

**ICT201 — Introduction au Génie Logiciel**  
**Université de Yaoundé I — Faculté des Sciences — Département d'Informatique**  
**Session : 2026/2027 · Examinateur : Pr. Kimbi Xaveria**

Application web Spring Boot permettant de gérer des portefeuilles multi-devises (`XAF`, `USD`, `EUR`), d'administrer des taux de change simulés, d'exécuter des transferts et paiements marchands avec calcul des frais, taxes et commissions, de consulter l'historique et les reçus, et de produire des rapports journaliers et mensuels.

---

## 1. Prérequis et stack technique

- **Java 21** (`java -version`)
- **Spring Boot 4.2.1** (Spring MVC, Spring Data JPA / Hibernate, Spring Security, Thymeleaf)
- **Base de données H2** (`jdbc:h2:file:./data/ewallet` en local, H2 en mémoire pour les tests)
- **Maven Wrapper** (`./mvnw` sous Linux/macOS, `.\mvnw.cmd` sous Windows)

---

## 2. Installation et démarrage

1. Cloner le dépôt et se placer à la racine du projet :
   ```bash
   git clone https://github.com/SCRUM-TEAM-ICT201/e-wallet.git
   cd e-wallet
   ```

2. Lancer l'application avec le profil `demo` (crée les comptes de démonstration au premier démarrage) :
   - **Linux / macOS** :
     ```bash
     ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
     ```
   - **Windows (PowerShell)** :
     ```powershell
     .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=demo"
     ```

3. Ouvrir l'application dans le navigateur :
   - Accueil : **http://localhost:8080/**
   - Connexion : **http://localhost:8080/login**

4. Exécuter la suite complète de tests (`111` tests unitaires et d'intégration) :
   ```bash
   ./mvnw test
   ```

---

## 3. Utilisateurs de démonstration (profil `demo`)

> Uniquement pour les tests locaux. Ne jamais utiliser ces identifiants en production.

| Identifiant | Mot de passe | Rôle | Statut | Solde initial particulier |
|---|---|---|---|---|
| `amina` | `Amina@2026` | `CLIENT` | `ACTIVE` | `250 000 XAF` |
| `daniel` | `Daniel@2026` | `CLIENT` | `ACTIVE` | `1 250 USD` |
| `marchand` | `Marchand@2026` | `MERCHANT` | `ACTIVE` | `0` |
| `admin` | `Admin@2026` | `ADMIN` | `ACTIVE` | `0` |
| `inactif` | `Inactif@2026` | `CLIENT` | `INACTIVE` | `0` (connexion refusée) |

Au démarrage, si la table `exchange_rates` est vide, `RateInitializer` insère également trois taux simulés initiaux :
- `1 USD = 600 XAF`
- `1 EUR = 650 XAF`
- `1 EUR = 1,08 USD`

---

## 4. Fonctionnalités et routes principales

| Rôle | Routes principales | Fonctionnalités |
|---|---|---|
| Public | `/`, `/login`, `/inscription` | Accueil, calculateur public, connexion, inscription (`CLIENT` ou `MERCHANT`) |
| `CLIENT` | `/client/dashboard`, `/client/transfert`, `/client/historique`, `/client/recu/{id}`, `/client/recharges` | Soldes multi-devises, transferts et paiements marchands, historique filtrable, reçu détaillé, demandes de recharge |
| `MERCHANT` | `/merchant/dashboard`, `/merchant/paiements` | Soldes, paiements reçus et détail des commissions prélevées |
| `ADMIN` | `/admin/dashboard`, `/admin/taux`, `/admin/rapports`, `/admin/recharges` | Gestion et historique des taux de change, rapports journaliers/mensuels par devise, validation des recharges |

---

## 5. Hypothèses académiques et règles métier

1. **Prototype pédagogique** : l'application est une simulation académique. Elle ne se connecte à aucune banque réelle, aucun réseau de cartes ni opérateur Mobile Money, et ne manipule aucun fonds réel.
2. **Taux de change simulés** : les taux sont saisis manuellement par l'administrateur (pas de taux de marché en temps réel). Chaque mise à jour ajoute une nouvelle ligne dans `exchange_rates` afin de conserver l'historique ; chaque transaction enregistre le taux utilisé.
3. **Convention des taux** : les taux sont enregistrés sous la forme **`1 deviseSource = rate deviseCible`** (ex. `USD → XAF : 600`). Si seule la paire inverse existe en base, le service calcule automatiquement le taux inverse (`1 / rate`).
4. **Frais, taxe et commission configurables** (dans `src/main/resources/application.properties`) :
   - Frais de transaction (`ewallet.fee-rate=0.025`, `ewallet.fixed-fee-xaf=100`) : `2,5 %` du montant source + `100 XAF` (ou équivalent converti si la devise source n'est pas le `XAF`).
   - Taxe (`ewallet.tax-rate=0.1925`) : `19,25 %` des frais de transaction. **Ce taux et cette structure de frais sont des hypothèses académiques et ne constituent pas un avis juridique ou fiscal.**
   - Commission commerçant (`ewallet.merchant-commission-rate=0.01`) : `1 %` du montant converti, déduite uniquement du règlement versé aux comptes `MERCHANT`.
5. **Précision et arrondi (`BigDecimal`)** :
   - Aucun calcul financier n'utilise `float` ou `double`.
   - Les calculs intermédiaires conservent `10` décimales (`MoneyUtils.CALCULATION_SCALE = 10`) avec `RoundingMode.HALF_UP`.
   - Les montants finaux affichés et réglés sont arrondis (`HALF_UP`) au nombre de décimales de la devise : **`0` décimale pour `XAF`**, **`2` décimales pour `USD` et `EUR`**.
6. **Atomicité et intégrité** : chaque transfert s'exécute dans une transaction `@Transactional` avec verrouillage pessimiste des portefeuilles. En cas de solde insuffisant ou d'erreur de validation, aucun solde n'est modifié.

---

## 6. Scénarios de test recommandés

1. **Transfert entre particuliers (exemple chiffré du TP)** :
   - Se connecter avec `amina` (`250 000 XAF`), transférer `10 000 XAF` vers `daniel` en `USD` (avec `1 USD = 600 XAF`).
   - Résultat attendu : frais `350 XAF` (`250 + 100`), taxe `67 XAF` (`350 × 19,25 % = 67,375` arrondi à `0` décimale en `XAF`), débit total `10 417 XAF`, crédit bénéficiaire `16,67 USD`, génération du reçu `/client/recu/{id}`.
2. **Paiement commerçant avec commission** :
   - Transférer `10 000 XAF` vers `marchand` en `USD`.
   - Résultat attendu : commission de `1 %` (`0,17 USD`) déduite du règlement marchand → `marchand` reçoit `16,50 USD` (visible dans `/merchant/paiements`).
3. **Solde insuffisant (atomicité)** :
   - Tenter d'envoyer un montant dont le total `montant + frais + taxe` dépasse le solde disponible.
   - Résultat attendu : message d'erreur explicite, aucun débit ni crédit effectué.
4. **Mise à jour d'un taux de change (`ADMIN`)** :
   - Se connecter avec `admin`, ouvrir `/admin/taux` et enregistrer `USD → XAF = 500`.
   - Vérifier que l'ancien taux reste visible dans l'historique et qu'un nouveau transfert de `10 000 XAF → USD` crédite `20,00 USD`.
5. **Rapports journaliers et mensuels (`ADMIN`)** :
   - Ouvrir `/admin/rapports` (vue `jour` et `mois`) et vérifier les totaux par devise (nombre de transactions, montants sources, frais, taxes, commissions et soldes des portefeuilles).

---

## 7. Documentation complémentaire

- [Documentation backend](README-BACKEND.md)
- [Guide d'intégration frontend / backend](docs/INTEGRATION-FRONTEND.md)
