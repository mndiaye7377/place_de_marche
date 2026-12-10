package performance;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import util.DBConnection;

/**
 * Crée le jeu de données demandé pour les mesures de performance.
 * À lancer uniquement dans une base de test vide ou dédiée à la performance.
 */
public class GenerateurDonnees {
    private static final int NOMBRE_VENDEURS = 50;
    private static final int NOMBRE_PRODUITS = 20000;
    private static final int NOMBRE_OFFRES = 50000;
    private static final int NOMBRE_COMMANDES = 10000;
    private static final int NOMBRE_CLIENTS = 1000;
    private static final int TAILLE_LOT = 1000;

    public static void main(String[] args) throws Exception {
        try (Connection connexion = DBConnection.getConnection()) {
            verifierBaseDeTest(connexion);
            connexion.setAutoCommit(false);
            try {
                long idCategorie = creerCategorie(connexion);
                List<Long> vendeurs = creerVendeurs(connexion);
                List<Long> boutiques = creerBoutiques(connexion, vendeurs);
                List<Long> produits = creerProduits(connexion, idCategorie);
                List<OffreCreee> offres = creerOffres(connexion, boutiques, produits);
                List<ClientCree> clients = creerClients(connexion);
                creerCommandes(connexion, offres, clients);
                augmenterStockDeTest(connexion, offres.get(0).idOffre);
                connexion.commit();
                System.out.println("Jeu de données créé avec succès :");
                System.out.println("- " + vendeurs.size() + " vendeurs");
                System.out.println("- " + produits.size() + " produits");
                System.out.println("- " + offres.size() + " offres");
                System.out.println("- " + NOMBRE_COMMANDES + " commandes");
                System.out.println("- " + clients.size() + " clients techniques pour la charge");
            } catch (Exception e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    private static void verifierBaseDeTest(Connection connexion) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Utilisateur "
                + "WHERE email LIKE 'perf_vendeur_%@load.test' "
                + "OR email LIKE 'perf_client_%@load.test'";
        try (PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {
            resultat.next();
            if (resultat.getInt(1) > 0) {
                throw new SQLException("Le jeu performance existe déjà. Utilisez une base de test neuve.");
            }
        }
    }

    private static long creerCategorie(Connection connexion) throws SQLException {
        String sql = "INSERT INTO Categorie (nom, tauxCommission) VALUES (?, NULL)";
        try (PreparedStatement requete = connexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            requete.setString(1, "Catalogue performance");
            requete.executeUpdate();
            return lireId(requete);
        }
    }

    private static List<Long> creerVendeurs(Connection connexion) throws SQLException {
        List<Long> ids = new ArrayList<>();
        String sql = "INSERT INTO Utilisateur "
                + "(nom, email, motDePasseHash, sel, telephone, role) VALUES (?, ?, ?, ?, ?, 'VENDEUR')";
        try (PreparedStatement requete = connexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < NOMBRE_VENDEURS; i++) {
                requete.setString(1, "Vendeur performance " + i);
                requete.setString(2, String.format("perf_vendeur_%02d@load.test", i));
                requete.setString(3, "HASH-TEST-NON-UTILISABLE-POUR-UNE-CONNEXION");
                requete.setString(4, "SEL-TEST");
                requete.setString(5, "000000000");
                requete.addBatch();
            }
            lireIdsLot(requete, ids);
        }
        return ids;
    }

    private static List<Long> creerBoutiques(Connection connexion, List<Long> vendeurs)
            throws SQLException {
        List<Long> ids = new ArrayList<>();
        String sql = "INSERT INTO Boutique (nom, description, coordonneesReversement, "
                + "statut, tauxCommission, idUtilisateur) VALUES (?, ?, ?, 'VALIDEE', NULL, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < vendeurs.size(); i++) {
                requete.setString(1, String.format("Boutique performance %02d", i));
                requete.setString(2, "Boutique générée pour les mesures de charge.");
                requete.setString(3, "TEST-" + i);
                requete.setLong(4, vendeurs.get(i));
                requete.addBatch();
            }
            lireIdsLot(requete, ids);
        }
        return ids;
    }

    private static List<Long> creerProduits(Connection connexion, long idCategorie)
            throws SQLException {
        List<Long> ids = new ArrayList<>();
        String sql = "INSERT INTO Produit (nom, description, marque, idCategorie) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < NOMBRE_PRODUITS; i++) {
                requete.setString(1, String.format("Produit performance %05d", i));
                requete.setString(2, "Produit de test pour mesurer la recherche du catalogue.");
                requete.setString(3, "Marque " + (i % 100));
                requete.setLong(4, idCategorie);
                requete.addBatch();
                if ((i + 1) % TAILLE_LOT == 0) {
                    lireIdsLot(requete, ids);
                }
            }
        }
        return ids;
    }

    private static List<OffreCreee> creerOffres(Connection connexion,
            List<Long> boutiques, List<Long> produits) throws SQLException {
        List<OffreCreee> offres = new ArrayList<>();
        String sql = "INSERT INTO Offre (prix, stockPhysique, stockReserve, seuilAlerte, "
                + "etat, active, idProduit, idBoutique) VALUES (?, 100000, 0, 5, 'NEUF', TRUE, ?, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < NOMBRE_OFFRES; i++) {
                int vendeur = i % NOMBRE_VENDEURS;
                int produit = (vendeur * 400 + i / NOMBRE_VENDEURS) % NOMBRE_PRODUITS;
                BigDecimal prix = BigDecimal.valueOf(1000L + (i % 100000));
                requete.setBigDecimal(1, prix);
                requete.setLong(2, produits.get(produit));
                requete.setLong(3, boutiques.get(vendeur));
                requete.addBatch();
                offres.add(new OffreCreee(0, boutiques.get(vendeur), prix));
                if ((i + 1) % TAILLE_LOT == 0) {
                    List<Long> ids = new ArrayList<>();
                    lireIdsLot(requete, ids);
                    int debut = offres.size() - ids.size();
                    for (int j = 0; j < ids.size(); j++) {
                        offres.get(debut + j).idOffre = ids.get(j);
                    }
                }
            }
        }
        return offres;
    }

    private static List<ClientCree> creerClients(Connection connexion) throws SQLException {
        List<Long> utilisateurs = new ArrayList<>();
        String sqlUtilisateur = "INSERT INTO Utilisateur "
                + "(nom, email, motDePasseHash, sel, telephone, role) "
                + "VALUES (?, ?, ?, ?, ?, 'CLIENT')";
        try (PreparedStatement requete = connexion.prepareStatement(
                sqlUtilisateur, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < NOMBRE_CLIENTS; i++) {
                requete.setString(1, "Client charge " + i);
                requete.setString(2, String.format("perf_client_%04d@load.test", i));
                requete.setString(3, "HASH-TEST-NON-UTILISABLE-POUR-UNE-CONNEXION");
                requete.setString(4, "SEL-TEST");
                requete.setString(5, "000000000");
                requete.addBatch();
            }
            lireIdsLot(requete, utilisateurs);
        }

        List<ClientCree> clients = new ArrayList<>();
        String sqlAdresse = "INSERT INTO Adresse (rue, ville, parDefaut, idUtilisateur) "
                + "VALUES (?, ?, TRUE, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(
                sqlAdresse, Statement.RETURN_GENERATED_KEYS)) {
            List<Long> adresses = new ArrayList<>();
            for (int i = 0; i < utilisateurs.size(); i++) {
                requete.setString(1, "Adresse test " + i);
                requete.setString(2, "Diamniadio");
                requete.setLong(3, utilisateurs.get(i));
                requete.addBatch();
            }
            lireIdsLot(requete, adresses);
            for (int i = 0; i < utilisateurs.size(); i++) {
                clients.add(new ClientCree(utilisateurs.get(i), adresses.get(i)));
            }
        }
        return clients;
    }

    private static void creerCommandes(Connection connexion, List<OffreCreee> offres,
            List<ClientCree> clients) throws SQLException {
        List<Long> commandes = new ArrayList<>();
        String sqlCommande = "INSERT INTO Commande (dateCreation, statut, total, idClient, idAdresse) "
                + "VALUES (NOW(), 'LIVREE', ?, ?, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(
                sqlCommande, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < NOMBRE_COMMANDES; i++) {
                ClientCree client = clients.get(i % clients.size());
                OffreCreee offre = offres.get(i % offres.size());
                requete.setBigDecimal(1, offre.prix);
                requete.setLong(2, client.idUtilisateur);
                requete.setLong(3, client.idAdresse);
                requete.addBatch();
                if ((i + 1) % TAILLE_LOT == 0) {
                    lireIdsLot(requete, commandes);
                }
            }
        }

        List<Long> sousCommandes = new ArrayList<>();
        String sqlSousCommande = "INSERT INTO SousCommande "
                + "(statut, sousTotal, commission, netVendeur, idCommande, idBoutique) "
                + "VALUES ('LIVREE', ?, ?, ?, ?, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(
                sqlSousCommande, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < NOMBRE_COMMANDES; i++) {
                OffreCreee offre = offres.get(i % offres.size());
                BigDecimal commission = offre.prix.multiply(new BigDecimal("0.1000"))
                        .setScale(2, java.math.RoundingMode.HALF_UP);
                requete.setBigDecimal(1, offre.prix);
                requete.setBigDecimal(2, commission);
                requete.setBigDecimal(3, offre.prix.subtract(commission));
                requete.setLong(4, commandes.get(i));
                requete.setLong(5, offre.idBoutique);
                requete.addBatch();
                if ((i + 1) % TAILLE_LOT == 0) {
                    lireIdsLot(requete, sousCommandes);
                }
            }
        }

        String sqlLigne = "INSERT INTO LigneCommande "
                + "(quantite, prixUnitaire, tauxCommission, idSousCommande, idOffre) "
                + "VALUES (1, ?, 0.1000, ?, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(sqlLigne)) {
            for (int i = 0; i < NOMBRE_COMMANDES; i++) {
                OffreCreee offre = offres.get(i % offres.size());
                requete.setBigDecimal(1, offre.prix);
                requete.setLong(2, sousCommandes.get(i));
                requete.setLong(3, offre.idOffre);
                requete.addBatch();
                if ((i + 1) % TAILLE_LOT == 0) {
                    requete.executeBatch();
                    requete.clearBatch();
                }
            }
        }
    }

    private static void augmenterStockDeTest(Connection connexion, long idOffre)
            throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(
                "UPDATE Offre SET stockPhysique = 50000000 WHERE idOffre = ?")) {
            requete.setLong(1, idOffre);
            requete.executeUpdate();
        }
    }

    private static void lireIdsLot(PreparedStatement requete, List<Long> ids)
            throws SQLException {
        requete.executeBatch();
        try (ResultSet cles = requete.getGeneratedKeys()) {
            while (cles.next()) {
                ids.add(cles.getLong(1));
            }
        }
        requete.clearBatch();
    }

    private static long lireId(PreparedStatement requete) throws SQLException {
        try (ResultSet cles = requete.getGeneratedKeys()) {
            if (cles.next()) {
                return cles.getLong(1);
            }
        }
        throw new SQLException("MySQL n'a pas retourné l'identifiant créé.");
    }

    private static class OffreCreee {
        private long idOffre;
        private final long idBoutique;
        private final BigDecimal prix;

        private OffreCreee(long idOffre, long idBoutique, BigDecimal prix) {
            this.idOffre = idOffre;
            this.idBoutique = idBoutique;
            this.prix = prix;
        }
    }

    private static class ClientCree {
        private final long idUtilisateur;
        private final long idAdresse;

        private ClientCree(long idUtilisateur, long idAdresse) {
            this.idUtilisateur = idUtilisateur;
            this.idAdresse = idAdresse;
        }
    }
}
