package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import util.DBConnection;

/** Requêtes MySQL pour les avis des clients. */
public class AvisDaoJdbc {

    // Avis clients
    // -----------------------------------------------------------------

    public long deposerAvis(long idClient, long idLigne, int note, String commentaire)
            throws SQLException {
        if (note < 1 || note > 5) {
            throw new IllegalArgumentException("La note doit être comprise entre 1 et 5.");
        }
        String verifier = "SELECT lc.idLigne FROM LigneCommande lc "
                + "JOIN SousCommande sc ON sc.idSousCommande = lc.idSousCommande "
                + "JOIN Commande c ON c.idCommande = sc.idCommande "
                + "WHERE lc.idLigne = ? AND c.idClient = ? AND sc.statut = 'LIVREE'";
        try (Connection connexion = DBConnection.getConnection()) {
            try (PreparedStatement requete = connexion.prepareStatement(verifier)) {
                requete.setLong(1, idLigne);
                requete.setLong(2, idClient);
                try (ResultSet resultat = requete.executeQuery()) {
                    if (!resultat.next()) {
                        throw new SQLException("Vous pouvez noter uniquement un article livré de votre commande.");
                    }
                }
            }

            String sql = "INSERT INTO Avis (note, commentaire, dateAvis, idLigne, idUtilisateur) "
                    + "VALUES (?, ?, CURDATE(), ?, ?)";
            try (PreparedStatement requete = connexion.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {
                requete.setInt(1, note);
                requete.setString(2, commentaire);
                requete.setLong(3, idLigne);
                requete.setLong(4, idClient);
                requete.executeUpdate();
                return lireNouvelIdentifiant(requete);
            }
        }
    }

    public List<String> lignesACommenter(long idClient) throws SQLException {
        List<String> lignes = new ArrayList<>();
        String sql = "SELECT lc.idLigne, p.nom, sc.statut FROM LigneCommande lc "
                + "JOIN SousCommande sc ON sc.idSousCommande = lc.idSousCommande "
                + "JOIN Commande c ON c.idCommande = sc.idCommande "
                + "JOIN Offre o ON o.idOffre = lc.idOffre "
                + "JOIN Produit p ON p.idProduit = o.idProduit "
                + "LEFT JOIN Avis a ON a.idLigne = lc.idLigne "
                + "WHERE c.idClient = ? AND sc.statut = 'LIVREE' AND a.idAvis IS NULL "
                + "ORDER BY lc.idLigne DESC";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    lignes.add("Ligne " + resultat.getLong("idLigne") + " - "
                            + resultat.getString("nom") + " | " + resultat.getString("statut"));
                }
            }
        }
        return lignes;
    }

    // -----------------------------------------------------------------
    public List<String> avisProduit(long idProduit) throws SQLException {
        List<String> avis = new ArrayList<>();
        String sql = "SELECT a.note, a.commentaire, a.dateAvis, u.nom FROM Avis a "
                + "JOIN LigneCommande lc ON lc.idLigne = a.idLigne "
                + "JOIN Offre o ON o.idOffre = lc.idOffre "
                + "JOIN Utilisateur u ON u.idUtilisateur = a.idUtilisateur "
                + "WHERE o.idProduit = ? ORDER BY a.dateAvis DESC";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idProduit);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    avis.add(resultat.getString("nom") + " | note "
                            + resultat.getInt("note") + "/5 | "
                            + resultat.getDate("dateAvis") + " | "
                            + resultat.getString("commentaire"));
                }
            }
        }
        return avis;
    }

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
