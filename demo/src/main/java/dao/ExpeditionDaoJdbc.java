package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import util.DBConnection;

/** Requêtes MySQL pour les expéditions et leur suivi. */
public class ExpeditionDaoJdbc {

    // Expédition et suivi des colis
    // -----------------------------------------------------------------

    public long creerExpedition(long idVendeur, long idSousCommande,
            String transporteur, String numeroSuivi) throws SQLException {
        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                String verifier = "SELECT sc.idCommande, sc.statut FROM SousCommande sc "
                        + "JOIN Boutique b ON b.idBoutique = sc.idBoutique "
                        + "WHERE sc.idSousCommande = ? AND b.idUtilisateur = ? FOR UPDATE";
                long idCommande;
                String statut;
                try (PreparedStatement requete = connexion.prepareStatement(verifier)) {
                    requete.setLong(1, idSousCommande);
                    requete.setLong(2, idVendeur);
                    try (ResultSet resultat = requete.executeQuery()) {
                        if (!resultat.next()) {
                            throw new SQLException("Sous-commande introuvable ou accès refusé.");
                        }
                        idCommande = resultat.getLong("idCommande");
                        statut = resultat.getString("statut");
                    }
                }
                if (!"PAYEE".equals(statut) && !"EN_PREPARATION".equals(statut)) {
                    throw new SQLException("Cette sous-commande n'est pas encore payée.");
                }

                String sql = "INSERT INTO Expedition (transporteur, numeroSuivi, idSousCommande) "
                        + "VALUES (?, ?, ?)";
                long idExpedition;
                try (PreparedStatement requete = connexion.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
                    requete.setString(1, transporteur);
                    requete.setString(2, numeroSuivi);
                    requete.setLong(3, idSousCommande);
                    requete.executeUpdate();
                    idExpedition = lireNouvelIdentifiant(requete);
                }

                ajouterEvenement(connexion, idExpedition, "PREPAREE");
                try (PreparedStatement requete = connexion.prepareStatement(
                        "UPDATE SousCommande SET statut = 'EN_PREPARATION' WHERE idSousCommande = ?")) {
                    requete.setLong(1, idSousCommande);
                    requete.executeUpdate();
                }
                mettreAJourStatutCommande(connexion, idCommande);
                connexion.commit();
                return idExpedition;
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public void ajouterEvenementSuivi(long idVendeur, long idSousCommande,
            model.TypeEvenement type) throws SQLException {
        if (type == null || type == model.TypeEvenement.PREPAREE) {
            throw new IllegalArgumentException("Choisissez un nouvel état du colis.");
        }

        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                long idCommande;
                long idExpedition;
                String statutActuel;
                String sql = "SELECT sc.idCommande, sc.statut, e.idExpedition "
                        + "FROM SousCommande sc JOIN Boutique b ON b.idBoutique = sc.idBoutique "
                        + "JOIN Expedition e ON e.idSousCommande = sc.idSousCommande "
                        + "WHERE sc.idSousCommande = ? AND b.idUtilisateur = ? FOR UPDATE";
                try (PreparedStatement requete = connexion.prepareStatement(sql)) {
                    requete.setLong(1, idSousCommande);
                    requete.setLong(2, idVendeur);
                    try (ResultSet resultat = requete.executeQuery()) {
                        if (!resultat.next()) {
                            throw new SQLException("Expédition introuvable ou accès refusé.");
                        }
                        idCommande = resultat.getLong("idCommande");
                        statutActuel = resultat.getString("statut");
                        idExpedition = resultat.getLong("idExpedition");
                    }
                }

                String dernierEvenement = null;
                try (PreparedStatement requete = connexion.prepareStatement(
                        "SELECT typeEvenement FROM EvenementSuivi WHERE idExpedition = ? "
                        + "ORDER BY dateHeure DESC, idEvenement DESC LIMIT 1")) {
                    requete.setLong(1, idExpedition);
                    try (ResultSet resultat = requete.executeQuery()) {
                        if (resultat.next()) {
                            dernierEvenement = resultat.getString("typeEvenement");
                        }
                    }
                }

                if (type == model.TypeEvenement.EXPEDIEE
                        && (!"EN_PREPARATION".equals(statutActuel)
                        || !"PREPAREE".equals(dernierEvenement))) {
                    throw new SQLException("Le colis doit être préparé avant son expédition.");
                }
                if (type == model.TypeEvenement.EN_TRANSIT
                        && (!"EXPEDIEE".equals(statutActuel)
                        || !"EXPEDIEE".equals(dernierEvenement))) {
                    throw new SQLException("Le colis doit être expédié avant le transport.");
                }
                if (type == model.TypeEvenement.LIVREE
                        && (!"EXPEDIEE".equals(statutActuel)
                        || !("EXPEDIEE".equals(dernierEvenement)
                        || "EN_TRANSIT".equals(dernierEvenement)))) {
                    throw new SQLException("Le colis doit être expédié avant d'être livré.");
                }

                ajouterEvenement(connexion, idExpedition, type.name());
                String nouveauStatut = type == model.TypeEvenement.LIVREE
                        ? "LIVREE" : "EXPEDIEE";
                try (PreparedStatement requete = connexion.prepareStatement(
                        "UPDATE SousCommande SET statut = ? WHERE idSousCommande = ?")) {
                    requete.setString(1, nouveauStatut);
                    requete.setLong(2, idSousCommande);
                    requete.executeUpdate();
                }
                mettreAJourStatutCommande(connexion, idCommande);
                connexion.commit();
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    private void ajouterEvenement(Connection connexion, long idExpedition, String type)
            throws SQLException {
        String sql = "INSERT INTO EvenementSuivi (typeEvenement, dateHeure, idExpedition) "
                + "VALUES (?, NOW(), ?)";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setString(1, type);
            requete.setLong(2, idExpedition);
            requete.executeUpdate();
        }
    }

    private void mettreAJourStatutCommande(Connection connexion, long idCommande)
            throws SQLException {
        String sql = "UPDATE Commande SET statut = CASE "
                + "WHEN NOT EXISTS (SELECT 1 FROM SousCommande WHERE idCommande = ? AND statut <> 'LIVREE') "
                + "THEN 'LIVREE' "
                + "WHEN EXISTS (SELECT 1 FROM SousCommande WHERE idCommande = ? "
                + "AND statut IN ('EXPEDIEE', 'LIVREE')) THEN 'EXPEDIEE' "
                + "ELSE 'EN_PREPARATION' END WHERE idCommande = ?";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idCommande);
            requete.setLong(2, idCommande);
            requete.setLong(3, idCommande);
            requete.executeUpdate();
        }
    }

    public List<String> suiviCommande(long idClient, long idCommande) throws SQLException {
        List<String> suivi = new ArrayList<>();
        String sql = "SELECT sc.idSousCommande, e.transporteur, e.numeroSuivi, "
                + "ev.typeEvenement, ev.dateHeure FROM Commande c "
                + "JOIN SousCommande sc ON sc.idCommande = c.idCommande "
                + "LEFT JOIN Expedition e ON e.idSousCommande = sc.idSousCommande "
                + "LEFT JOIN EvenementSuivi ev ON ev.idExpedition = e.idExpedition "
                + "WHERE c.idCommande = ? AND c.idClient = ? "
                + "ORDER BY sc.idSousCommande, ev.dateHeure";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idCommande);
            requete.setLong(2, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    String transporteur = resultat.getString("transporteur");
                    if (transporteur == null) {
                        suivi.add("Sous-commande " + resultat.getLong("idSousCommande")
                                + " : en attente de préparation.");
                    } else {
                        suivi.add("Sous-commande " + resultat.getLong("idSousCommande")
                                + " | " + transporteur + " | suivi "
                                + resultat.getString("numeroSuivi") + " | "
                                + resultat.getString("typeEvenement") + " | "
                                + resultat.getTimestamp("dateHeure"));
                    }
                }
            }
        }
        return suivi;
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
