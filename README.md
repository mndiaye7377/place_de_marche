# Place de marché multi-vendeurs

Ce projet est une application de bureau écrite en Java. Elle permet à des clients de consulter des offres et de gérer leur panier, aux vendeurs de gérer leurs offres et leur stock, et à un administrateur de gérer les boutiques et le catalogue.

Le projet utilise **Java 17**, **Swing**, **JDBC**, **Maven** et **MySQL 8**. Il n'utilise pas Spring, Hibernate ni d'autre framework de persistance.

## 1. Ce qui fonctionne

- **Comptes** : création d'un compte client et connexion.
- **Boutiques** : demande d'ouverture, validation et suspension par l'administrateur.
- **Catalogue** : création de catégories et de produits.
- **Offres** : publication d'offres par les vendeurs et gestion du stock.
- **Panier** : consultation des offres, ajout, modification et retrait d'articles.

Les modules de commande, paiement, livraison, avis et statistiques ne sont pas encore développés dans cette version.

## 2. Organisation des fichiers

- `demo/src/main/java/model` : les classes qui représentent les données (utilisateur, produit, boutique, offre...).
- `demo/src/main/java/dao` : les échanges avec la base de données, dans `MarketplaceDaoJdbc.java`.
- `demo/src/main/java/service` : les règles de fonctionnement de l'application.
- `demo/src/main/java/ui` : les fenêtres et les boutons de l'application.
- `demo/src/main/java/util` : la connexion à MySQL et la protection des mots de passe.
- `demo/src/main/resources/config.properties` : les paramètres de connexion à MySQL.
- `sql/schema.sql` : création de la base et des tables.
- `sql/data.sql` : quelques données d'exemple.
- `docs/diagrammeClasse.PNG` : diagramme de classes du projet.

## 3. Ce qu'il faut installer

1. Java JDK 17 ou une version plus récente.
2. Maven.
3. MySQL 8.

## 4. Préparer la base de données

1. Ouvrir MySQL Workbench ou un autre logiciel MySQL.
2. Ouvrir le fichier `sql/schema.sql` et exécuter tout son contenu. Il crée la base `marche` et ses tables.
3. Ouvrir ensuite `sql/data.sql` et exécuter son contenu pour ajouter les données d'exemple.

Le fichier `data.sql` est prévu pour une base nouvellement créée. Ne l'exécutez pas plusieurs fois sur la même base.

## 5. Configurer la connexion

Ouvrir le fichier `demo/src/main/resources/config.properties` et adapter ces trois lignes à votre installation MySQL :

```properties
db.url=jdbc:mysql://localhost:3306/marche
db.user=root
db.password=VOTRE_MOT_DE_PASSE
```

Remplacer `VOTRE_MOT_DE_PASSE` par le mot de passe de votre compte MySQL. Laisser la valeur vide si votre compte MySQL n'a pas de mot de passe.

## 6. Lancer l'application

Ouvrir un terminal dans le dossier `demo`, puis exécuter ces commandes une par une :

```text
mvn clean compile
mvn test
mvn exec:java
```

La fenêtre de connexion s'ouvre après le lancement. Il faut une connexion MySQL active pour utiliser l'application.

## 7. Créer un compte administrateur

L'inscription depuis l'application crée un compte client. Pour transformer votre compte en administrateur :

1. Créer un compte depuis la fenêtre d'inscription.
2. Dans MySQL Workbench, exécuter la requête suivante en remplaçant l'adresse e-mail :

```sql
UPDATE Utilisateur
SET role = 'ADMIN'
WHERE email = 'votre-adresse@example.com';
```

3. Se déconnecter puis se reconnecter pour charger le nouveau rôle.

## 8. Présentation rapide des rôles

- **Client** : consulter les offres, gérer son panier et demander l'ouverture d'une boutique.
- **Vendeur** : publier ses offres, consulter ses offres et modifier leur stock.
- **Administrateur** : valider ou suspendre les boutiques, créer les catégories et les produits.

Les boutons affichés dans la fenêtre principale dépendent du rôle du compte connecté.
