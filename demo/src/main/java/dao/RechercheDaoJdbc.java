package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import util.DBConnection;

/** Requêtes MySQL pour la recherche à facettes et la pagination du catalogue. */
public class RechercheDaoJdbc {

    private static final int TAILLE_MAX_PAGE = 50;

    public List<String> rechercherOffres(String motCle, Long idCategorie,
            java.math.BigDecimal prixMinimum, java.math.BigDecimal prixMaximum,
            String etat, String marque) throws SQLException {
        return rechercherOffres(motCle, idCategorie, prixMinimum, prixMaximum,
                etat, marque, 0, TAILLE_MAX_PAGE);
    }

    /** Retourne une seule page ; la taille ne peut jamais dépasser 50 lignes. */
    public List<String> rechercherOffres(String motCle, Long idCategorie,
            java.math.BigDecimal prixMinimum, java.math.BigDecimal prixMaximum,
            String etat, String marque, int page, int taillePage) throws SQLException {
        verifierPagination(page, taillePage);
        List<String> offres = new ArrayList<>();
        String sql = "SELECT o.idOffre, p.nom, p.marque, c.nom AS categorie, "
                + "b.nom AS boutique, o.prix, o.stockPhysique - o.stockReserve AS disponible, o.etat "
                + "FROM Offre o JOIN Produit p ON p.idProduit = o.idProduit "
                + "JOIN Categorie c ON c.idCategorie = p.idCategorie "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE o.active = TRUE AND b.statut = 'VALIDEE' "
                + "AND o.stockPhysique > o.stockReserve "
                + "AND (? = '' OR p.nom LIKE CONCAT('%', ?, '%') "
                + "OR p.description LIKE CONCAT('%', ?, '%')) "
                + "AND (? IS NULL OR c.idCategorie = ?) "
                + "AND (? IS NULL OR o.prix >= ?) "
                + "AND (? IS NULL OR o.prix <= ?) "
                + "AND (? = '' OR o.etat = ?) "
                + "AND (? = '' OR p.marque LIKE CONCAT('%', ?, '%')) "
                + "ORDER BY p.nom, o.idOffre LIMIT ? OFFSET ?";

        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            binderFiltres(requete, motCle, idCategorie, prixMinimum, prixMaximum, etat, marque);
            requete.setInt(14, taillePage);
            requete.setInt(15, page * taillePage);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    offres.add("#" + resultat.getLong("idOffre") + " - "
                            + resultat.getString("nom") + " | "
                            + resultat.getString("categorie") + " | "
                            + resultat.getString("marque") + " | "
                            + resultat.getString("boutique") + " | "
                            + resultat.getBigDecimal("prix") + " FCFA | stock "
                            + resultat.getInt("disponible") + " | "
                            + resultat.getString("etat"));
                }
            }
        }
        return offres;
    }

    public int compterOffres(String motCle, Long idCategorie,
            java.math.BigDecimal prixMinimum, java.math.BigDecimal prixMaximum,
            String etat, String marque) throws SQLException {
        String sql = "SELECT COUNT(*) FROM Offre o "
                + "JOIN Produit p ON p.idProduit = o.idProduit "
                + "JOIN Categorie c ON c.idCategorie = p.idCategorie "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE o.active = TRUE AND b.statut = 'VALIDEE' "
                + "AND o.stockPhysique > o.stockReserve "
                + "AND (? = '' OR p.nom LIKE CONCAT('%', ?, '%') "
                + "OR p.description LIKE CONCAT('%', ?, '%')) "
                + "AND (? IS NULL OR c.idCategorie = ?) "
                + "AND (? IS NULL OR o.prix >= ?) "
                + "AND (? IS NULL OR o.prix <= ?) "
                + "AND (? = '' OR o.etat = ?) "
                + "AND (? = '' OR p.marque LIKE CONCAT('%', ?, '%'))";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            binderFiltres(requete, motCle, idCategorie, prixMinimum, prixMaximum, etat, marque);
            try (ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                return resultat.getInt(1);
            }
        }
    }

    /** Pagination par curseur : évite de parcourir les lignes précédentes. */
    public List<String> rechercherOffresApresId(long dernierId, int taillePage)
            throws SQLException {
        if (dernierId < 0 || taillePage < 1 || taillePage > TAILLE_MAX_PAGE) {
            throw new IllegalArgumentException("Le curseur ou la taille de page est invalide.");
        }
        List<String> offres = new ArrayList<>();
        String sql = "SELECT o.idOffre, p.nom, p.marque, c.nom AS categorie, "
                + "b.nom AS boutique, o.prix, o.stockPhysique - o.stockReserve AS disponible, o.etat "
                + "FROM Offre o JOIN Produit p ON p.idProduit = o.idProduit "
                + "JOIN Categorie c ON c.idCategorie = p.idCategorie "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE o.idOffre > ? AND o.active = TRUE AND b.statut = 'VALIDEE' "
                + "AND o.stockPhysique > o.stockReserve ORDER BY o.idOffre LIMIT ?";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, dernierId);
            requete.setInt(2, taillePage);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    offres.add("#" + resultat.getLong("idOffre") + " - "
                            + resultat.getString("nom") + " | "
                            + resultat.getString("categorie") + " | "
                            + resultat.getString("marque") + " | "
                            + resultat.getString("boutique") + " | "
                            + resultat.getBigDecimal("prix") + " FCFA | stock "
                            + resultat.getInt("disponible") + " | "
                            + resultat.getString("etat"));
                }
            }
        }
        return offres;
    }

    public List<String> facettesRecherche() throws SQLException {
        List<String> facettes = new ArrayList<>();
        String categories = "SELECT CONCAT(c.idCategorie, ' - ', c.nom), COUNT(o.idOffre) AS nombre "
                + "FROM Categorie c JOIN Produit p ON p.idCategorie = c.idCategorie "
                + "JOIN Offre o ON o.idProduit = p.idProduit "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE o.active = TRUE AND b.statut = 'VALIDEE' "
                + "AND o.stockPhysique > o.stockReserve "
                + "GROUP BY c.idCategorie, c.nom ORDER BY c.nom";
        String marques = "SELECT p.marque, COUNT(o.idOffre) AS nombre "
                + "FROM Produit p JOIN Offre o ON o.idProduit = p.idProduit "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE o.active = TRUE AND b.statut = 'VALIDEE' "
                + "AND o.stockPhysique > o.stockReserve AND p.marque IS NOT NULL "
                + "AND p.marque <> '' GROUP BY p.marque ORDER BY p.marque";
        String etats = "SELECT o.etat, COUNT(*) AS nombre FROM Offre o "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE o.active = TRUE AND b.statut = 'VALIDEE' "
                + "AND o.stockPhysique > o.stockReserve GROUP BY o.etat ORDER BY o.etat";
        String prix = "SELECT CASE "
                + "WHEN o.prix < 10000 THEN 'moins de 10 000 FCFA' "
                + "WHEN o.prix < 50000 THEN 'de 10 000 à 49 999 FCFA' "
                + "ELSE '50 000 FCFA et plus' END AS tranche, COUNT(*) AS nombre "
                + "FROM Offre o JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE o.active = TRUE AND b.statut = 'VALIDEE' "
                + "AND o.stockPhysique > o.stockReserve GROUP BY tranche ORDER BY MIN(o.prix)";
        try (Connection connexion = DBConnection.getConnection()) {
            facettes.add("CATÉGORIES :");
            ajouterFacette(connexion, categories, facettes);
            facettes.add("");
            facettes.add("MARQUES :");
            ajouterFacette(connexion, marques, facettes);
            facettes.add("");
            facettes.add("ÉTAT DES PRODUITS :");
            ajouterFacette(connexion, etats, facettes);
            facettes.add("");
            facettes.add("PRIX :");
            ajouterFacette(connexion, prix, facettes);
        }
        return facettes;
    }

    private void binderFiltres(PreparedStatement requete, String motCle, Long idCategorie,
            java.math.BigDecimal prixMinimum, java.math.BigDecimal prixMaximum,
            String etat, String marque) throws SQLException {
        String recherche = motCle == null ? "" : motCle.trim();
        String etatRecherche = etat == null ? "" : etat.trim();
        String marqueRecherche = marque == null ? "" : marque.trim();
        requete.setString(1, recherche);
        requete.setString(2, recherche);
        requete.setString(3, recherche);
        if (idCategorie == null || idCategorie <= 0) {
            requete.setNull(4, Types.BIGINT);
            requete.setNull(5, Types.BIGINT);
        } else {
            requete.setLong(4, idCategorie);
            requete.setLong(5, idCategorie);
        }
        if (prixMinimum == null) {
            requete.setNull(6, Types.DECIMAL);
            requete.setNull(7, Types.DECIMAL);
        } else {
            requete.setBigDecimal(6, prixMinimum);
            requete.setBigDecimal(7, prixMinimum);
        }
        if (prixMaximum == null) {
            requete.setNull(8, Types.DECIMAL);
            requete.setNull(9, Types.DECIMAL);
        } else {
            requete.setBigDecimal(8, prixMaximum);
            requete.setBigDecimal(9, prixMaximum);
        }
        requete.setString(10, etatRecherche);
        requete.setString(11, etatRecherche);
        requete.setString(12, marqueRecherche);
        requete.setString(13, marqueRecherche);
    }

    private void verifierPagination(int page, int taillePage) {
        if (page < 0 || taillePage < 1 || taillePage > TAILLE_MAX_PAGE) {
            throw new IllegalArgumentException("La page ou sa taille est invalide (1 à 50 lignes).");
        }
    }

    private void ajouterFacette(Connection connexion, String sql, List<String> liste)
            throws SQLException {
        try (PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {
            while (resultat.next()) {
                liste.add(resultat.getString(1) + " (" + resultat.getInt(2) + ")");
            }
        }
    }
}
