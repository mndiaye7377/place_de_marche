# Refonte de l'interface — Place de marché multi-vendeurs

## Direction visuelle

- Palette bleu nuit, vert émeraude, blanc et gris très clair.
- Barre latérale fixe avec navigation selon le rôle connecté.
- Barre supérieure avec contexte de l'espace et état de session.
- Cartes de synthèse, panneaux de données, actions clairement hiérarchisées.
- Formulaires harmonisés et messages d'erreur français.
- Interface réalisée en Java Swing standard, sans dépendance graphique supplémentaire.

## Espaces

### Visiteur
- Catalogue public, recherche texte, filtres (catégorie, prix, état et marque), facettes et pagination.
- Accès direct à la connexion et à la création de compte.

### Client
- Tableau de bord personnel.
- Catalogue, panier multi-boutiques et adresses.
- Historique, paiement de test, annulation, remboursement simulé.
- Suivi des colis, avis après livraison, demande d'ouverture de boutique et facture imprimable.

### Vendeur
- Tableau de bord vendeur et indicateurs du service existant.
- Publication et gestion des offres, ajustement des stocks et seuils d'alerte.
- Sous-commandes de sa boutique, création d'expédition et mise à jour du suivi.
- Relevé vendeur, bon de préparation et étiquette d'expédition imprimables.

### Administrateur
- Vue d'ensemble des boutiques à valider et des commissions enregistrées.
- Validation ou suspension des boutiques.
- Création des catégories et des fiches produit du catalogue.

## Données et intégrité

Les indicateurs utilisent les informations renvoyées par les services existants. Aucun graphique temporel ni total fictif n'est fabriqué : le projet ne fournit pas encore de série historique adaptée à un graphique commercial. En l'absence de connexion MySQL, les panneaux affichent un état explicite au lieu de présenter des données inventées.

Le paiement et le remboursement demeurent des simulations locales comme indiqué dans le README. Aucun argent réel n'est débité et aucun transporteur externe n'est contacté.

## Captures de validation visuelle

Les captures ont été produites dans un environnement de prévisualisation sans base MySQL connectée. Elles valident la mise en page, les rôles et la navigation ; elles ne représentent pas des données commerciales réelles.

- `interface/connexion.png`
- `interface/tableau-de-bord-administrateur.png`
- `interface/espace-vendeur.png`
- `interface/espace-client.png`

## Lancement

Depuis la racine du projet :

- Windows : double-cliquer sur `run.bat`.
- Linux/macOS : exécuter `./run.sh`.

Pré-requis : JDK 17+, Maven et MySQL 8. La configuration MySQL est dans `demo/src/main/resources/config.properties`. Le lancement Maven télécharge le pilote JDBC défini dans `demo/pom.xml`.
