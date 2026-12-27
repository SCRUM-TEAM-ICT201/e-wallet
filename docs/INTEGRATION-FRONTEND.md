# Intégration du frontend avec le backend

Ce document s'adresse aux squads backend. Il indique, pour chaque page, la route, les données attendues et ce qu'il reste à raccorder.

Pour raccorder une page : remplacer l'appel à `SampleData` ou `TransferSettings` (repéré par `TODO backend`) par le service, puis retirer du gabarit la ligne `fragments :: exemple`, qui affiche l'étiquette « Données d'exemple ».

## Routes

| Exigence | Méthode et route | Rôle | État |
|---|---|---|---|
| Accueil public | `GET /` | tous | Taux et paramètres fixes |
| FR-01 | `GET /client/dashboard`, `GET /merchant/dashboard` | CLIENT, MERCHANT | Soldes réels, dernières opérations d'exemple |
| FR-02 | `GET /admin/taux` | ADMIN | Données d'exemple |
| FR-02 | `POST /admin/taux` | ADMIN | À raccorder, n'enregistre rien |
| FR-03 à FR-08 | `GET /client/transfert` | CLIENT | Soldes réels, taux et paramètres fixes |
| FR-03 à FR-08 | `POST /client/transfert` | CLIENT | À raccorder, ne débite rien |
| FR-08 | `GET /merchant/paiements` | MERCHANT | Données d'exemple |
| FR-09 | `GET /client/historique` | CLIENT | Données d'exemple |
| FR-09 | `GET /client/recu/{id}` | CLIENT | Données d'exemple |
| FR-10 | `GET /admin/rapports` | ADMIN | Données d'exemple |
| Hors fiche | `/client/recharges`, `/admin/recharges` | CLIENT, ADMIN | Raccordé |

`GET /client/historique/{id}` affiche le même reçu que `/client/recu/{id}`.

## Formulaires

**`POST /client/transfert`**

| Champ | Contenu |
|---|---|
| `destinataire` | email ou identifiant |
| `deviseSource`, `deviseCible` | `XAF`, `USD` ou `EUR` |
| `montant` | nombre avec un point, avant frais et taxe |

- Succès : rediriger vers `/client/recu/{id}`.
- Échec : renvoyer la vue `client/transfert` avec `erreur` et les valeurs saisies.
- En attendant le service, un envoi valide redirige vers `/client/transfert` avec `envoye = true` (flash) : la page affiche « Envoyé » avec l'étiquette « Démonstration », sans toucher au solde. Le `TODO backend` de `ClientController.envoyerTransfert` indique les lignes à remplacer.

**`POST /inscription`**

| Champ | Contenu |
|---|---|
| `fullName`, `emailOrUsername`, `password` | mot de passe de 6 caractères au minimum |
| `typeCompte` | `CLIENT` (par défaut) ou `MERCHANT` ; toute autre valeur, dont `ADMIN`, est refusée |

`README-BACKEND.md` demande de ne pas laisser un formulaire public choisir le rôle `MERCHANT`. Le formulaire le permet désormais : l'équipe doit confirmer ce choix, ou faire valider les comptes marchands par un administrateur.

**`POST /admin/taux`**

| Champ | Contenu |
|---|---|
| `deviseSource`, `deviseCible` | deux devises différentes |
| `taux` | strictement positif |
| `dateEffet` | `2026-12-27T08:00` |

- Rediriger vers `/admin/taux` avec l'attribut flash `success` ou `error`.
- Une mise à jour ajoute une ligne : les anciens taux sont conservés.

## Filtres (paramètres GET, facultatifs)

- `/client/historique` : `type` (`TRANSFER` ou `MERCHANT_PAYMENT`), `du`, `au` (`AAAA-MM-JJ`).
- `/admin/rapports` : `periode` (`jour` ou `mois`), `date` (`AAAA-MM-JJ`).

## Données attendues par les pages

Les vues sont dans `com.scrumteam.ewallet.web` :

| Classe | Attribut du modèle | Page |
|---|---|---|
| `TransactionView` | `transactions`, `transaction`, `paiements` | historique, reçu, paiements |
| `ExchangeRateView` | `taux` | taux de change |
| `ReportView` | `rapport` | rapports |

`TransactionView` reprend les champs de la table `transactions` de la fiche, sauf `status`, que les pages n'affichent pas. Elle ajoute `incoming` : vrai si l'utilisateur connecté est le destinataire.

## Conventions

- **Taux** : 1 devise source = `rate` devise cible. Sur un reçu, le taux est exprimé en XAF pour une unité étrangère dès que le XAF intervient.
- **Arrondi** : `HALF_UP`, 0 décimale en XAF et 2 en USD et EUR, comme `MoneyUtils`. L'aperçu arrondit les frais, la taxe et le montant converti séparément, puis additionne : 10 000 + 350 + 67 = 10 417 XAF pour l'exemple de la fiche.
- **Pourcentages** : `19.25` signifie 19,25 %.

## À décider avec le backend

`TaxeCalculator` arrondit la taxe à 2 décimales pour toutes les devises (67,38 XAF), alors que `Currency` fixe 0 décimale pour le XAF (67 XAF). Une seule règle doit être retenue et documentée.

## Statuts affichés

- Attributs flash `success` et `error` : avis en haut de l'écran.
- `data-attente="Texte…"` sur un bouton d'envoi : texte affiché pendant la requête.

## Thèmes et illustrations

Les couleurs sont des variables de `static/css/app.css`, écrites `light-dark(clair, sombre)`. Les illustrations (`templates/illustrations.html`) utilisent ces mêmes variables. Une page qui n'écrit aucune couleur en dur fonctionne donc dans les deux thèmes.
