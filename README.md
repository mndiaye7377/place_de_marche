# Place de marché multi-vendeurs

Application de bureau Java qui permet à plusieurs vendeurs de proposer des produits et à des clients de les acheter dans un panier commun.

Le projet utilise **Java 17**, **Swing**, **JDBC**, **Maven** et **MySQL 8**. Il n'utilise pas Spring, Hibernate, JPA ou une API REST.


## 0. Interface repensée

L'interface Swing a été entièrement réorganisée autour d'une charte bleu nuit / vert émeraude : écran de connexion dédié, navigation latérale, tableau de bord et espaces distincts selon les rôles Client, Vendeur et Administrateur. Les actions sont regroupées par activité métier (catalogue, panier, commandes, offres, boutiques, expéditions, commissions et documents).

Les captures et le descriptif de la nouvelle interface sont disponibles dans `docs/INTERFACE-REPENSEE.md`. Pour lancer le projet depuis sa racine, utilisez `run.bat` sous Windows ou `./run.sh` sous Linux/macOS.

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

- Paiement simulé : l'utilisateur choisit si le paiement de test est accepté ou refusé. La confirmation utilise un identifiant de transaction unique et peut être répétée sans retirer le stock une seconde fois.
- Si le paiement est accepté, le stock réservé est retiré du stock physique.
- Si le paiement est refusé, la commande reste en attente jusqu'à un nouvel essai ou son expiration.
- Calcul de la commission enregistré au moment de la commande.
- Le taux appliqué est choisi dans cet ordre : taux de la boutique, taux de la catégorie, puis taux par défaut de la plateforme (10 %).
- Calcul du montant net vendeur : sous-total moins commission.
- Remboursement complet simulé avant expédition. Le statut devient `REMBOURSEE` et les quantités sont remises dans le stock.

### Interfaces et impression

- Visiteur : consultation des offres sans compte, recherche par mot-clé, filtres par catégorie, prix, état et marque, affichage des valeurs de filtres et navigation par pages de 10 offres (taille maximale autorisée par le service : 50).
- Client : espace personnel pour le panier, les commandes, les paiements simulés, le suivi et les avis.
- Vendeur : espace personnel pour les offres, les sous-commandes, la préparation et le suivi des colis.
- Administrateur : espace de gestion des boutiques, catégories et produits.
- Tableaux de bord : résumé du panier et des commandes côté client ; sous-commandes à traiter, offres sous le seuil de stock et chiffre d'affaires du mois côté vendeur ; boutiques à valider et commissions côté administrateur.
- Impression avec aperçu : facture client par commande, bon de préparation par sous-commande, étiquette d'expédition et relevé vendeur sur une période.

Pour enregistrer un document en PDF, choisir une imprimante PDF du système, par exemple « Microsoft Print to PDF ».

### Expédition, suivi et avis

- Création d'une expédition par sous-commande.
- Enregistrement du transporteur et du numéro de suivi.
- Suivi des étapes : colis préparé, expédié, en transit et livré. Les transitions non prévues sont refusées.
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
- `demo/src/main/java/performance` : génération du jeu de données volumineux et injecteur de charge.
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


## 10. Tests des règles de gestion

Le dossier `demo/src/test/java/service/ReglesGestionTest.java` contient 15 tests d'intégration qui couvrent RG-01 à RG-15. Ils créent leurs propres données de test ; ils doivent donc être exécutés uniquement sur la base `marche_test`, jamais sur la base de production ou sur les données de démonstration. Le schéma isolé est fourni dans `sql/schema-test.sql`.

1. Dans MySQL Workbench, exécuter tout le fichier `sql/schema-test.sql`. Il crée la base `marche_test` et ses tables.
2. Ouvrir un terminal dans `demo`. Lancer les tests en indiquant la base de test et les identifiants MySQL :

```text
mvn -Ddb.url=jdbc:mysql://localhost:3306/marche_test -Ddb.user=root -Ddb.password=VOTRE_MOT_DE_PASSE test
```

Les tests utilisent la vraie base MySQL et vérifient les transactions. Ils ne sont pas des tests unitaires isolés avec une base simulée. Les données des tests restent dans `marche_test` ; pour repartir à zéro, supprimer uniquement cette base de test puis réexécuter `sql/schema-test.sql`.

## 11. Jeu de données et test de charge

Ces deux programmes sont rangés dans `demo/src/main/java/performance`. Ils ne doivent pas être lancés sur `marche` ni sur une base contenant des données réelles.

1. Créer la base de performance avec `sql/schema-test.sql` (elle s'appelle `marche_test`).
2. Dans un terminal ouvert dans `demo`, générer les données :

```text
mvn -Ddb.url=jdbc:mysql://localhost:3306/marche_test -Ddb.user=root -Ddb.password=VOTRE_MOT_DE_PASSE exec:java -Dexec.mainClass=performance.GenerateurDonnees
```

Le programme génère 50 vendeurs, 20 000 produits, 50 000 offres, 1 000 clients techniques et 10 000 commandes. Il utilise des lots JDBC (`executeBatch`) et refuse de recréer un jeu de données si les comptes de performance existent déjà. Les comptes générés ont des hachages fictifs : ils servent uniquement aux mesures, pas à une connexion normale.

3. Lancer ensuite la campagne demandée :

```text
mvn -Ddb.url=jdbc:mysql://localhost:3306/marche_test -Ddb.user=root -Ddb.password=VOTRE_MOT_DE_PASSE exec:java -Dexec.mainClass=performance.InjecteurCharge
```

Par défaut, le programme utilise 100 threads pendant 300 secondes (5 minutes), avec 70 % de recherches, 20 % de consultations de fiches produit et 10 % de créations de commandes. Les résultats affichent les temps p95 et moyens, les succès, les erreurs et le débit. Pour un essai court avant la campagne complète, ajouter `-Dexec.args="10 15"` (10 threads pendant 15 secondes).

**Ne pas annoncer un résultat de performance avant d'avoir lancé la campagne sur la machine cible.** Noter la configuration MySQL, le processeur, la mémoire, le système d'exploitation et les valeurs affichées par le programme.

## 12. Vérifier les requêtes avec EXPLAIN

Dans MySQL Workbench, ouvrir `sql/diagnostic-performance.sql` et exécuter les requêtes avec `EXPLAIN ANALYZE` (ou `EXPLAIN` si votre version MySQL ne le prend pas en charge). Comparer la pagination par numéro de page (`LIMIT ... OFFSET ...`) à la pagination par curseur (`idOffre > dernierId`). Garder une capture du plan, le nombre de lignes estimées/analysées et la durée. Le fichier `sql/schema-test.sql` reprend les index du schéma de l'application.

La pagination SQL est présente et la taille maximale d'une page est limitée à 50. En revanche, le projet ne contient pas encore de pool JDBC, de cache TTL en mémoire ni d'index FULLTEXT. Ces optimisations doivent être ajoutées seulement après avoir observé les plans et les mesures sur MySQL ; il ne serait pas fiable de prétendre qu'elles ont déjà amélioré les temps de réponse.

## 13. Vérification Git et contributions

Le ZIP distribué ne contient pas le dossier `.git`. Il est donc impossible de vérifier les branches, les auteurs, les dates ou les contributions à partir de cette archive. Dans le dépôt Git complet, exécuter notamment :

```text
git branch -a
git log --oneline --decorate --all
git shortlog -sne --all
git log --stat --all
git status --short
```

Les contributions du rapport final doivent être remplies à partir de ces résultats et des branches réellement fusionnées. Ne pas attribuer des fichiers ou des tâches à un membre sans preuve dans l'historique.
