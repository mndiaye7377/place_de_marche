# Place de marché multi-vendeurs

Application de bureau Java qui permet à plusieurs vendeurs de proposer des produits et à des clients de les acheter dans un panier commun.

Le projet utilise **Java 17**, **Swing**, **JDBC**, **Maven** et **MySQL 8**. Il n'utilise pas Spring, Hibernate, JPA ou une API REST.

## 1. Fonctionnalités disponibles

### Comptes, boutiques et catalogue

- Création d'un compte client et connexion.
- Demande d'ouverture d'une boutique par un client.
- Validation, suspension et fermeture d'une boutique par l'administrateur.
- Création de catégories et de produits par l'administrateur.
- Publication d'offres et gestion du stock par les vendeurs.

### Panier et commandes

- Consultation des offres disponibles.
- Recherche par mot-clé, catégorie, prix minimum, prix maximum, état et marque.
- Affichage des filtres disponibles avec le nombre d'offres par catégorie, marque, état et tranche de prix.
- Ajout, modification et retrait d'articles du panier.
- Création d'une seule commande à partir du panier, même si les articles viennent de plusieurs boutiques.
- Création automatique d'une sous-commande pour chaque boutique.
- Vérification du stock et réservation des quantités lors de la création de la commande.
- Ajout et choix d'une adresse de livraison appartenant au client.
- Annulation d'une commande non payée. Les articles reviennent dans le panier et le stock réservé est libéré.
- Expiration automatique après 15 minutes sans paiement. Le statut devient `EXPIREE`, différent de `ANNULEE`. Les articles reviennent aussi dans le panier. L'application vérifie les commandes au démarrage et chaque minute tant qu'elle reste ouverte.

### Paiement et commissions

- Paiement simulé : l'utilisateur choisit si le paiement de test est accepté ou refusé.
- Si le paiement est accepté, le stock réservé est retiré du stock physique.
- Si le paiement est refusé, la commande reste en attente jusqu'à un nouvel essai ou son expiration.
- Calcul de la commission enregistré au moment de la commande.
- Le taux appliqué est choisi dans cet ordre : taux de la catégorie, taux de la boutique, puis taux par défaut de la plateforme.
- Calcul du montant net vendeur : sous-total moins commission.
- Remboursement complet simulé avant expédition. Le statut devient `REMBOURSEE` et les quantités sont remises dans le stock.

### Interfaces et impression

- Visiteur : consultation des offres sans compte, recherche par mot-clé, filtres par catégorie, prix, état et marque, affichage des valeurs de filtres et navigation par pages de 10 offres.
- Client : espace personnel pour le panier, les commandes, les paiements simulés, le suivi et les avis.
- Vendeur : espace personnel pour les offres, les sous-commandes, la préparation et le suivi des colis.
- Administrateur : espace de gestion des boutiques, catégories et produits.
- Tableaux de bord : résumé du panier et des commandes côté client ; sous-commandes à traiter, offres sous le seuil de stock et chiffre d'affaires du mois côté vendeur ; boutiques à valider et commissions côté administrateur.
- Impression avec aperçu : facture client par commande, bon de préparation par sous-commande, étiquette d'expédition et relevé vendeur sur une période.

Pour enregistrer un document en PDF, choisir une imprimante PDF du système, par exemple « Microsoft Print to PDF ».

### Expédition, suivi et avis

- Création d'une expédition par sous-commande.
- Enregistrement du transporteur et du numéro de suivi.
- Suivi des étapes : colis préparé, expédié, en transit et livré.
- Consultation du suivi par le client.
- Avis de 1 à 5 étoiles uniquement sur un article livré.
- Un seul avis est autorisé par ligne de commande.

**Limite volontaire :** le paiement est une simulation locale. Aucun argent réel n'est débité et aucun transporteur externe n'est contacté.

## 2. Organisation du projet

- `demo/src/main/java/model` : les classes qui représentent les données (client, produit, commande, paiement...).
- `demo/src/main/java/dao` : les requêtes SQL, séparées par sujet (`MarketplaceDaoJdbc`, `CommandeDaoJdbc`, `RechercheDaoJdbc`, `PaiementDaoJdbc`, `ExpeditionDaoJdbc` et `AvisDaoJdbc`).
- `demo/src/main/java/service` : les règles de fonctionnement, avec une classe par sujet (commandes, paiements, recherche, livraison et avis).
- `demo/src/main/java/ui` : les fenêtres et les boutons Swing.
- `demo/src/main/java/util` : la connexion à MySQL et la protection des mots de passe.
- `demo/src/main/resources/config.properties` : les paramètres de connexion.
- `demo/src/test/java` : les tests automatiques.
- `sql/schema.sql` : création des tables et des index.
- `sql/data.sql` : données de démonstration.
- `docs/diagrammeClasse.PNG` : diagramme de classes fourni dans le projet.

## 3. Logiciels nécessaires

1. Java JDK 17 ou une version plus récente.
2. Maven.
3. MySQL 8.

## 4. Préparer la base de données

Pour une première installation :

1. Ouvrir MySQL Workbench ou un autre logiciel MySQL.
2. Exécuter tout le contenu de `sql/schema.sql`.
3. Exécuter ensuite tout le contenu de `sql/data.sql`.

Le fichier `data.sql` ajoute trois boutiques et trois offres de démonstration. Les trois offres appartiennent à des vendeurs différents : cela permet de tester une commande multi-vendeurs.

**Attention :** `data.sql` est prévu pour une base nouvellement créée. Ne l'exécutez pas deux fois. Si vous devez repartir de zéro, la commande `DROP DATABASE marche;` supprime toutes les données de cette base. Ne l'exécutez que si vous acceptez de perdre ces données, puis relancez `schema.sql` et `data.sql`.

## 5. Configurer MySQL

Ouvrir `demo/src/main/resources/config.properties` et adapter les paramètres :

```properties
db.url=jdbc:mysql://localhost:3306/marche
db.user=root
db.password=
```

Remplacer `db.user` et `db.password` par les informations de votre installation MySQL. La valeur du mot de passe peut rester vide si votre compte MySQL n'en possède pas.

Ne partagez pas un fichier contenant votre vrai mot de passe MySQL. Avant de publier le projet, vérifiez que le fichier de configuration ne contient aucune information secrète.

## 6. Compiler, tester et lancer

Ouvrir un terminal dans le dossier `demo`, puis exécuter ces commandes une par une :

```text
mvn clean compile
mvn test
mvn exec:java
```

Une connexion MySQL active est nécessaire pour utiliser les fonctionnalités de l'application.

## 7. Créer les comptes de démonstration

L'inscription dans l'application crée un compte client.

Pour créer un compte administrateur de test :

1. Créer un compte depuis la fenêtre d'inscription.
2. Dans MySQL Workbench, exécuter la requête suivante en remplaçant l'adresse e-mail :

```sql
UPDATE Utilisateur
SET role = 'ADMIN'
WHERE email = 'votre-adresse@example.com';
```

3. Se déconnecter puis se reconnecter.

Pour tester plusieurs vendeurs, créer des comptes clients séparés, demander une boutique avec chaque compte, puis faire valider les boutiques avec le compte administrateur. La validation donne automatiquement le rôle vendeur.

## 8. Parcours de test conseillé

1. Connectez-vous avec un compte client et consultez les offres.
2. Recherchez une offre avec un filtre ou ajoutez-en une au panier.
3. Ajoutez si possible une offre d'une deuxième boutique.
4. Ajoutez une adresse avec « Ajouter une adresse », puis créez la commande en la choisissant dans la liste affichée.
5. Ouvrez « Mes commandes » : la commande principale et son montant s'affichent.
6. Choisissez « Paiement accepté » pour confirmer la commande. Essayez aussi « Paiement refusé » sur une autre commande pour vérifier le cas d'échec.
7. Connectez-vous avec un compte vendeur et ouvrez « Mes commandes ». Chaque vendeur ne voit que les sous-commandes de sa boutique, avec le sous-total, la commission et le montant net.
8. Créez une expédition, puis mettez à jour le suivi : EXPÉDIÉE, EN_TRANSIT et LIVRÉE.
9. Revenez au compte client, consultez le suivi et laissez un avis sur la ligne livrée.
10. Pour tester un remboursement, créez et payez une autre commande, puis demandez le remboursement avant de créer une expédition.
11. Pour tester l'expiration, créez une commande et ne la payez pas. Laissez l'application ouverte plus de 15 minutes : son statut passera à `EXPIREE` et le stock sera libéré.

## 9. Règles simples à retenir

- Une commande non payée garde les articles en réservation pendant 15 minutes.
- Une commande `ANNULEE` ou `EXPIREE` libère le stock réservé.
- Une commande payée diminue le stock physique.
- Le remboursement complet est disponible uniquement avant la création de l'expédition. Le statut devient `REMBOURSEE`.
- La livraison est suivie séparément pour chaque boutique, car chaque boutique possède sa propre sous-commande.
- Un client ne peut pas modifier ou annuler la commande d'un autre client.
- Un vendeur ne peut gérer que les commandes et les offres de sa boutique.
- Le paiement et le remboursement sont des démonstrations, pas des services financiers réels.
