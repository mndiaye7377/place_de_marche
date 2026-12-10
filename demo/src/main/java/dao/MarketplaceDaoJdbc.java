package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import model.Boutique;
import model.Categorie;
import model.Etat;
import model.Offre;
import model.Produit;
import model.Role;
import model.StatutBoutique;
import model.Utilisateur;
import util.DBConnection;

/**
 * Regroupe les échanges entre l'application et la base de données MySQL.
 * Chaque méthode prépare une requête, l'exécute puis ferme ses ressources.
 */
public class MarketplaceDaoJdbc {

    // -----------------------------------------------------------------
    // Comptes utilisateurs
    // -----------------------------------------------------------------

    public long creer(Utilisateur utilisateur) throws SQLException {
        String sql = "INSERT INTO Utilisateur "
                + "(nom, email, motDePasseHash, sel, telephone, role) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            requete.setString(1, utilisateur.getNom());
            requete.setString(2, utilisateur.getEmail());
            requete.setString(3, utilisateur.getMotDePasseHash());
            requete.setString(4, utilisateur.getSel());
            requete.setString(5, utilisateur.getTelephone());
            requete.setString(6, utilisateur.getRole().name());
            requete.executeUpdate();

            return lireNouvelIdentifiant(requete);
        }
    }

    public Utilisateur parEmail(String email) throws SQLException {
        String sql = "SELECT * FROM Utilisateur WHERE email = ?";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setString(1, email);

            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) {
                    return null;
                }

                return new Utilisateur(
                        resultat.getLong("idUtilisateur"),
                        resultat.getString("nom"),
                        resultat.getString("email"),
                        resultat.getString("motDePasseHash"),
                        resultat.getString("sel"),
                        resultat.getString("telephone"),
                        Role.valueOf(resultat.getString("role"))
                );
            }
        }
    }

    // -----------------------------------------------------------------
    // Boutiques
    // -----------------------------------------------------------------

    public long creer(long idUtilisateur, Boutique boutique) throws SQLException {
        String sql = "INSERT INTO Boutique "
                + "(nom, description, coordonneesReversement, statut, tauxCommission, idUtilisateur) "
                + "VALUES (?, ?, ?, 'EN_ATTENTE', ?, ?)";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            requete.setString(1, boutique.getNom());
            requete.setString(2, boutique.getDescription());
            requete.setString(3, boutique.getCoordonneesReversement());
            requete.setBigDecimal(4, boutique.getTauxCommission());
            requete.setLong(5, idUtilisateur);
            requete.executeUpdate();

            return lireNouvelIdentifiant(requete);
        }
    }

    public void statut(long idBoutique, StatutBoutique statut) throws SQLException {
        String sql = "UPDATE Boutique SET statut = ? WHERE idBoutique = ?";

        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);

            try {
                try (PreparedStatement requete = connexion.prepareStatement(sql)) {
                    requete.setString(1, statut.name());
                    requete.setLong(2, idBoutique);

                    if (requete.executeUpdate() != 1) {
                        throw new SQLException("Boutique introuvable.");
                    }
                }

                if (statut == StatutBoutique.SUSPENDUE || statut == StatutBoutique.FERMEE) {
                    String desactiverOffres =
                            "UPDATE Offre SET active = FALSE WHERE idBoutique = ?";

                    try (PreparedStatement requete = connexion.prepareStatement(desactiverOffres)) {
                        requete.setLong(1, idBoutique);
                        requete.executeUpdate();
                    }
                }

                if (statut == StatutBoutique.VALIDEE) {
                    String changerRole = "UPDATE Utilisateur u "
                            + "JOIN Boutique b ON b.idUtilisateur = u.idUtilisateur "
                            + "SET u.role = 'VENDEUR' WHERE b.idBoutique = ?";

                    try (PreparedStatement requete = connexion.prepareStatement(changerRole)) {
                        requete.setLong(1, idBoutique);
                        requete.executeUpdate();
                    }
                }

                connexion.commit();
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public List<String> boutiquesEnAttente() throws SQLException {
        List<String> boutiques = new ArrayList<>();
        String sql = "SELECT idBoutique, nom, statut FROM Boutique "
                + "WHERE statut = 'EN_ATTENTE' ORDER BY idBoutique";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {

            while (resultat.next()) {
                String ligne = resultat.getLong("idBoutique") + " - "
                        + resultat.getString("nom") + " ("
                        + resultat.getString("statut") + ")";
                boutiques.add(ligne);
            }
        }

        return boutiques;
    }

    // -----------------------------------------------------------------
    // Catalogue : catégories et produits
    // -----------------------------------------------------------------

    public long categorie(Categorie categorie) throws SQLException {
        String sql = "INSERT INTO Categorie (nom, idParent) VALUES (?, ?)";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            requete.setString(1, categorie.getNom());

            if (categorie.getParent() == null) {
                requete.setNull(2, Types.BIGINT);
            } else {
                requete.setLong(2, categorie.getParent().getId());
            }

            requete.executeUpdate();
            return lireNouvelIdentifiant(requete);
        }
    }

    public long produit(Produit produit) throws SQLException {
        String sql = "INSERT INTO Produit (nom, description, marque, idCategorie) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            requete.setString(1, produit.getNom());
            requete.setString(2, produit.getDescription());
            requete.setString(3, produit.getMarque());
            requete.setLong(4, produit.getIdCategorie());
            requete.executeUpdate();

            return lireNouvelIdentifiant(requete);
        }
    }

    public List<String> categoriesEtProduits() throws SQLException {
        List<String> categories = new ArrayList<>();
        String sql = "SELECT c.idCategorie, c.nom, COUNT(p.idProduit) AS nombreProduits "
                + "FROM Categorie c LEFT JOIN Produit p ON p.idCategorie = c.idCategorie "
                + "GROUP BY c.idCategorie, c.nom ORDER BY c.nom";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {

            while (resultat.next()) {
                categories.add(resultat.getLong("idCategorie") + " - "
                        + resultat.getString("nom") + " ("
                        + resultat.getInt("nombreProduits") + " produits)");
            }
        }

        return categories;
    }

    /** Affiche une fiche produit et ses offres actives sans charger tout le catalogue. */
    public List<String> consulterProduit(long idProduit) throws SQLException {
        List<String> lignes = new ArrayList<>();
        String sql = "SELECT p.nom, p.description, p.marque, c.nom AS categorie, "
                + "o.prix, o.stockPhysique - o.stockReserve AS disponible, o.etat, b.nom AS boutique "
                + "FROM Produit p JOIN Categorie c ON c.idCategorie = p.idCategorie "
                + "LEFT JOIN Offre o ON o.idProduit = p.idProduit AND o.active = TRUE "
                + "LEFT JOIN Boutique b ON b.idBoutique = o.idBoutique AND b.statut = 'VALIDEE' "
                + "WHERE p.idProduit = ? ORDER BY b.nom";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idProduit);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    String boutique = resultat.getString("boutique");
                    if (boutique == null) {
                        lignes.add(resultat.getString("nom") + " | "
                                + resultat.getString("categorie") + " | aucune offre active");
                    } else {
                        lignes.add(resultat.getString("nom") + " | "
                                + resultat.getString("categorie") + " | "
                                + resultat.getString("marque") + " | " + boutique + " | "
                                + resultat.getBigDecimal("prix") + " FCFA | stock "
                                + resultat.getInt("disponible") + " | " + resultat.getString("etat"));
                    }
                }
            }
        }
        if (lignes.isEmpty()) {
            throw new SQLException("Ce produit n'existe pas.");
        }
        return lignes;
    }

    public List<String> produits() throws SQLException {
        List<String> produits = new ArrayList<>();
        String sql = "SELECT p.idProduit, p.nom, c.nom AS nomCategorie "
                + "FROM Produit p JOIN Categorie c ON c.idCategorie = p.idCategorie "
                + "ORDER BY p.nom";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {

            while (resultat.next()) {
                produits.add(resultat.getLong("idProduit") + " - "
                        + resultat.getString("nom") + " ["
                        + resultat.getString("nomCategorie") + "]");
            }
        }

        return produits;
    }

    // -----------------------------------------------------------------
    // Offres et gestion du stock
    // -----------------------------------------------------------------

    public long creer(Offre offre, long idVendeur) throws SQLException {
        String sql = "INSERT INTO Offre "
                + "(prix, stockPhysique, stockReserve, seuilAlerte, etat, active, idProduit, idBoutique) "
                + "SELECT ?, ?, 0, ?, ?, TRUE, ?, b.idBoutique "
                + "FROM Boutique b "
                + "WHERE b.idBoutique = ? AND b.idUtilisateur = ? AND b.statut = 'VALIDEE'";

        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);

            try {
                long idOffre;

                try (PreparedStatement requete = connexion.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {

                    requete.setBigDecimal(1, offre.getPrix());
                    requete.setInt(2, offre.getStockPhysique());
                    requete.setInt(3, offre.getSeuilAlerte());
                    requete.setString(4, offre.getEtat().name());
                    requete.setLong(5, offre.getIdProduit());
                    requete.setLong(6, offre.getIdBoutique());
                    requete.setLong(7, idVendeur);

                    if (requete.executeUpdate() != 1) {
                        throw new SQLException("Boutique non validée ou accès refusé.");
                    }

                    idOffre = lireNouvelIdentifiant(requete);
                }

                if (offre.getStockPhysique() > 0) {
                    String sqlMouvement = "INSERT INTO MouvementStock "
                            + "(typeMouvement, quantite, dateMouvement, idOffre) "
                            + "VALUES ('ENTREE', ?, NOW(), ?)";

                    try (PreparedStatement requete = connexion.prepareStatement(sqlMouvement)) {
                        requete.setInt(1, offre.getStockPhysique());
                        requete.setLong(2, idOffre);
                        requete.executeUpdate();
                    }
                }

                connexion.commit();
                return idOffre;
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public void ajusterStock(long idOffre, long idVendeur, int nouveauStock)
            throws SQLException {
        if (nouveauStock < 0) {
            throw new IllegalArgumentException("Le stock ne peut pas être négatif.");
        }

        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);

            try {
                int ancienStock;
                int stockReserve;
                String verifierOffre = "SELECT o.stockPhysique, o.stockReserve "
                        + "FROM Offre o JOIN Boutique b ON b.idBoutique = o.idBoutique "
                        + "WHERE o.idOffre = ? AND b.idUtilisateur = ? FOR UPDATE";

                try (PreparedStatement requete = connexion.prepareStatement(verifierOffre)) {
                    requete.setLong(1, idOffre);
                    requete.setLong(2, idVendeur);

                    try (ResultSet resultat = requete.executeQuery()) {
                        if (!resultat.next()) {
                            throw new SQLException("Offre introuvable ou accès refusé.");
                        }

                        ancienStock = resultat.getInt("stockPhysique");
                        stockReserve = resultat.getInt("stockReserve");
                    }
                }

                if (nouveauStock < stockReserve) {
                    throw new SQLException("Le nouveau stock est inférieur au stock réservé.");
                }

                String modifierStock = "UPDATE Offre SET stockPhysique = ?, version = version + 1 "
                        + "WHERE idOffre = ?";

                try (PreparedStatement requete = connexion.prepareStatement(modifierStock)) {
                    requete.setInt(1, nouveauStock);
                    requete.setLong(2, idOffre);
                    requete.executeUpdate();
                }

                if (nouveauStock != ancienStock) {
                    String ajouterMouvement = "INSERT INTO MouvementStock "
                            + "(typeMouvement, quantite, dateMouvement, idOffre) "
                            + "VALUES ('AJUSTEMENT', ?, NOW(), ?)";

                    try (PreparedStatement requete = connexion.prepareStatement(ajouterMouvement)) {
                        requete.setInt(1, Math.abs(nouveauStock - ancienStock));
                        requete.setLong(2, idOffre);
                        requete.executeUpdate();
                    }
                }

                connexion.commit();
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public void activerOffre(long idOffre, long idVendeur, boolean active)
            throws SQLException {
        String sql = "UPDATE Offre o JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "SET o.active = ? WHERE o.idOffre = ? AND b.idUtilisateur = ? "
                + "AND b.statut = 'VALIDEE'";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setBoolean(1, active);
            requete.setLong(2, idOffre);
            requete.setLong(3, idVendeur);

            if (requete.executeUpdate() != 1) {
                throw new SQLException("Offre introuvable ou accès refusé.");
            }
        }
    }

    public long boutiqueDuVendeur(long idUtilisateur) throws SQLException {
        String sql = "SELECT idBoutique FROM Boutique WHERE idUtilisateur = ?";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setLong(1, idUtilisateur);

            try (ResultSet resultat = requete.executeQuery()) {
                if (resultat.next()) {
                    return resultat.getLong("idBoutique");
                }
            }
        }

        return -1;
    }

    public List<String> offresVendeur(long idUtilisateur) throws SQLException {
        List<String> offres = new ArrayList<>();
        String sql = "SELECT o.idOffre, p.nom, o.prix, o.stockPhysique, "
                + "o.stockReserve, o.etat, o.active "
                + "FROM Offre o JOIN Produit p ON p.idProduit = o.idProduit "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE b.idUtilisateur = ? ORDER BY o.idOffre DESC";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setLong(1, idUtilisateur);

            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    int disponible = resultat.getInt("stockPhysique")
                            - resultat.getInt("stockReserve");
                    String statut = resultat.getBoolean("active") ? "active" : "inactive";

                    offres.add("#" + resultat.getLong("idOffre") + " - "
                            + resultat.getString("nom") + " | "
                            + resultat.getBigDecimal("prix") + " FCFA | disponible "
                            + disponible + " | " + resultat.getString("etat")
                            + " | " + statut);
                }
            }
        }

        return offres;
    }

    public List<String> offresDisponibles() throws SQLException {
        List<String> offres = new ArrayList<>();
        String sql = "SELECT o.idOffre, p.nom, b.nom AS nomBoutique, o.prix, "
                + "o.stockPhysique - o.stockReserve AS stockDisponible, o.etat "
                + "FROM Offre o JOIN Produit p ON p.idProduit = o.idProduit "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE o.active = TRUE AND b.statut = 'VALIDEE' "
                + "AND o.stockPhysique > o.stockReserve ORDER BY p.nom";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {

            while (resultat.next()) {
                offres.add("#" + resultat.getLong("idOffre") + " | "
                        + resultat.getString("nom") + " | "
                        + resultat.getString("nomBoutique") + " | "
                        + resultat.getBigDecimal("prix") + " FCFA | stock "
                        + resultat.getInt("stockDisponible") + " | "
                        + resultat.getString("etat"));
            }
        }

        return offres;
    }

    // -----------------------------------------------------------------
    // Panier
    // -----------------------------------------------------------------

    public long panier(long idClient) throws SQLException {
        String rechercher = "SELECT idPanier FROM Panier WHERE idUtilisateur = ?";

        try (Connection connexion = DBConnection.getConnection()) {
            try (PreparedStatement requete = connexion.prepareStatement(rechercher)) {
                requete.setLong(1, idClient);

                try (ResultSet resultat = requete.executeQuery()) {
                    if (resultat.next()) {
                        return resultat.getLong("idPanier");
                    }
                }
            }

            String creer = "INSERT INTO Panier (idUtilisateur) VALUES (?)";

            try (PreparedStatement requete = connexion.prepareStatement(
                    creer, Statement.RETURN_GENERATED_KEYS)) {
                requete.setLong(1, idClient);
                requete.executeUpdate();
                return lireNouvelIdentifiant(requete);
            }
        }
    }

    public void ajouter(long idPanier, long idOffre, int quantite) throws SQLException {
        if (quantite < 1) {
            throw new IllegalArgumentException("La quantité doit être supérieure à zéro.");
        }

        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);

            try {
                int stockDisponible;
                String verifierStock = "SELECT o.stockPhysique - o.stockReserve AS disponible "
                        + "FROM Offre o JOIN Boutique b ON b.idBoutique = o.idBoutique "
                        + "WHERE o.idOffre = ? AND o.active = TRUE "
                        + "AND b.statut = 'VALIDEE' FOR UPDATE";

                try (PreparedStatement requete = connexion.prepareStatement(verifierStock)) {
                    requete.setLong(1, idOffre);

                    try (ResultSet resultat = requete.executeQuery()) {
                        if (!resultat.next()) {
                            throw new SQLException("Cette offre n'est pas disponible.");
                        }

                        stockDisponible = resultat.getInt("disponible");
                    }
                }

                int quantiteActuelle = 0;
                String rechercherLigne = "SELECT quantite FROM LignePanier "
                        + "WHERE idPanier = ? AND idOffre = ?";

                try (PreparedStatement requete = connexion.prepareStatement(rechercherLigne)) {
                    requete.setLong(1, idPanier);
                    requete.setLong(2, idOffre);

                    try (ResultSet resultat = requete.executeQuery()) {
                        if (resultat.next()) {
                            quantiteActuelle = resultat.getInt("quantite");
                        }
                    }
                }

                if (quantiteActuelle + quantite > stockDisponible) {
                    throw new SQLException("Le stock disponible est insuffisant.");
                }

                String ajouterLigne = "INSERT INTO LignePanier (idPanier, idOffre, quantite) "
                        + "VALUES (?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE quantite = quantite + VALUES(quantite)";

                try (PreparedStatement requete = connexion.prepareStatement(ajouterLigne)) {
                    requete.setLong(1, idPanier);
                    requete.setLong(2, idOffre);
                    requete.setInt(3, quantite);
                    requete.executeUpdate();
                }

                connexion.commit();
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public void modifier(long idPanier, long idOffre, int quantite) throws SQLException {
        if (quantite <= 0) {
            retirer(idPanier, idOffre);
            return;
        }

        String sql = "UPDATE LignePanier lp "
                + "JOIN Offre o ON o.idOffre = lp.idOffre "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "SET lp.quantite = ? "
                + "WHERE lp.idPanier = ? AND lp.idOffre = ? AND o.active = TRUE "
                + "AND b.statut = 'VALIDEE' "
                + "AND ? <= o.stockPhysique - o.stockReserve";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setInt(1, quantite);
            requete.setLong(2, idPanier);
            requete.setLong(3, idOffre);
            requete.setInt(4, quantite);

            if (requete.executeUpdate() != 1) {
                throw new SQLException("Stock insuffisant ou offre indisponible.");
            }
        }
    }

    public void retirer(long idPanier, long idOffre) throws SQLException {
        String sql = "DELETE FROM LignePanier WHERE idPanier = ? AND idOffre = ?";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setLong(1, idPanier);
            requete.setLong(2, idOffre);
            requete.executeUpdate();
        }
    }

    public List<String> contenuPanier(long idUtilisateur) throws SQLException {
        List<String> lignes = new ArrayList<>();
        String sql = "SELECT o.idOffre, p.nom, lp.quantite, "
                + "(lp.quantite * o.prix) AS total "
                + "FROM Panier pa JOIN LignePanier lp ON lp.idPanier = pa.idPanier "
                + "JOIN Offre o ON o.idOffre = lp.idOffre "
                + "JOIN Produit p ON p.idProduit = o.idProduit "
                + "WHERE pa.idUtilisateur = ? ORDER BY p.nom";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {

            requete.setLong(1, idUtilisateur);

            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    lignes.add("Offre " + resultat.getLong("idOffre") + " - "
                            + resultat.getString("nom") + " x"
                            + resultat.getInt("quantite") + " - "
                            + resultat.getBigDecimal("total") + " FCFA");
                }
            }
        }

        return lignes;
    }

    // -----------------------------------------------------------------
    // Méthode commune : lire l'identifiant créé par MySQL
    // -----------------------------------------------------------------

    private long lireNouvelIdentifiant(PreparedStatement requete) throws SQLException {
        try (ResultSet resultat = requete.getGeneratedKeys()) {
            if (resultat.next()) {
                return resultat.getLong(1);
            }
        }

        throw new SQLException("La base de données n'a pas retourné d'identifiant.");
    }
}
