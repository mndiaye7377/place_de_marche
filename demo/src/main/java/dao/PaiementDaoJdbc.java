package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import util.DBConnection;

/** Requêtes MySQL pour les paiements de test et les remboursements. */
public class PaiementDaoJdbc {

    // Paiement simulé et remboursement complet
    // -----------------------------------------------------------------

    public void simulerPaiement(long idClient, long idCommande, boolean paiementAccepte)
            throws SQLException {
        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                verifierCommandeEnAttente(connexion, idClient, idCommande);

                java.math.BigDecimal montant;
                try (PreparedStatement requete = connexion.prepareStatement(
                        "SELECT total FROM Commande WHERE idCommande = ? FOR UPDATE")) {
                    requete.setLong(1, idCommande);
                    try (ResultSet resultat = requete.executeQuery()) {
                        resultat.next();
                        montant = resultat.getBigDecimal("total");
                    }
                }

                String statutPaiement = paiementAccepte ? "VALIDE" : "ECHOUE";
                String transaction = "SIM-" + idCommande + "-" + System.currentTimeMillis();
                String sqlPaiement = "INSERT INTO Paiement "
                        + "(idTransaction, montant, statut, datePaiement, idCommande) "
                        + "VALUES (?, ?, ?, NOW(), ?)";
                try (PreparedStatement requete = connexion.prepareStatement(sqlPaiement)) {
                    requete.setString(1, transaction);
                    requete.setBigDecimal(2, montant);
                    requete.setString(3, statutPaiement);
                    requete.setLong(4, idCommande);
                    requete.executeUpdate();
                }

                if (paiementAccepte) {
                    confirmerStockCommande(connexion, idCommande);
                    try (PreparedStatement requete = connexion.prepareStatement(
                            "UPDATE Commande SET statut = 'PAYEE' WHERE idCommande = ?")) {
                        requete.setLong(1, idCommande);
                        requete.executeUpdate();
                    }
                    try (PreparedStatement requete = connexion.prepareStatement(
                            "UPDATE SousCommande SET statut = 'CONFIRMEE' WHERE idCommande = ?")) {
                        requete.setLong(1, idCommande);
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

    private void confirmerStockCommande(Connection connexion, long idCommande)
            throws SQLException {
        List<OffreQuantite> lignes = lireOffresCommande(connexion, idCommande);
        for (OffreQuantite ligne : lignes) {
            String sql = "UPDATE Offre SET stockPhysique = stockPhysique - ?, "
                    + "stockReserve = stockReserve - ?, version = version + 1 "
                    + "WHERE idOffre = ? AND stockPhysique >= ? AND stockReserve >= ?";
            try (PreparedStatement requete = connexion.prepareStatement(sql)) {
                requete.setInt(1, ligne.quantite);
                requete.setInt(2, ligne.quantite);
                requete.setLong(3, ligne.idOffre);
                requete.setInt(4, ligne.quantite);
                requete.setInt(5, ligne.quantite);
                if (requete.executeUpdate() != 1) {
                    throw new SQLException("Le stock réservé a changé. Contactez l'administrateur.");
                }
            }
            enregistrerMouvement(connexion, ligne.idOffre, "SORTIE", ligne.quantite);
        }
    }

    public long rembourserCommande(long idClient, long idCommande) throws SQLException {
        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                java.math.BigDecimal montant;
                String verifier = "SELECT total FROM Commande WHERE idCommande = ? "
                        + "AND idClient = ? AND statut IN ('PAYEE', 'EN_PREPARATION') FOR UPDATE";
                try (PreparedStatement requete = connexion.prepareStatement(verifier)) {
                    requete.setLong(1, idCommande);
                    requete.setLong(2, idClient);
                    try (ResultSet resultat = requete.executeQuery()) {
                        if (!resultat.next()) {
                            throw new SQLException("Cette commande ne peut pas être remboursée.");
                        }
                        montant = resultat.getBigDecimal("total");
                    }
                }

                String compterExpeditions = "SELECT COUNT(*) FROM Expedition e "
                        + "JOIN SousCommande sc ON sc.idSousCommande = e.idSousCommande "
                        + "WHERE sc.idCommande = ?";
                try (PreparedStatement requete = connexion.prepareStatement(compterExpeditions)) {
                    requete.setLong(1, idCommande);
                    try (ResultSet resultat = requete.executeQuery()) {
                        resultat.next();
                        if (resultat.getInt(1) > 0) {
                            throw new SQLException("Le remboursement automatique est possible avant l'expédition.");
                        }
                    }
                }

                long idPaiement = -1;
                String paiement = "SELECT idPaiement FROM Paiement WHERE idCommande = ? "
                        + "AND statut = 'VALIDE' ORDER BY idPaiement DESC LIMIT 1 FOR UPDATE";
                try (PreparedStatement requete = connexion.prepareStatement(paiement)) {
                    requete.setLong(1, idCommande);
                    try (ResultSet resultat = requete.executeQuery()) {
                        if (resultat.next()) {
                            idPaiement = resultat.getLong("idPaiement");
                        }
                    }
                }
                if (idPaiement < 0) {
                    throw new SQLException("Aucun paiement validé n'a été trouvé.");
                }

                String ajouter = "INSERT INTO Remboursement "
                        + "(montant, dateRemboursement, idPaiement) VALUES (?, NOW(), ?)";
                long idRemboursement;
                try (PreparedStatement requete = connexion.prepareStatement(
                        ajouter, Statement.RETURN_GENERATED_KEYS)) {
                    requete.setBigDecimal(1, montant);
                    requete.setLong(2, idPaiement);
                    requete.executeUpdate();
                    idRemboursement = lireNouvelIdentifiant(requete);
                }

                try (PreparedStatement requete = connexion.prepareStatement(
                        "UPDATE Paiement SET statut = 'REMBOURSE' WHERE idPaiement = ?")) {
                    requete.setLong(1, idPaiement);
                    requete.executeUpdate();
                }

                remettreStockApresRemboursement(connexion, idCommande);
                try (PreparedStatement requete = connexion.prepareStatement(
                        "UPDATE SousCommande SET statut = 'REMBOURSEE' WHERE idCommande = ?")) {
                    requete.setLong(1, idCommande);
                    requete.executeUpdate();
                }
                try (PreparedStatement requete = connexion.prepareStatement(
                        "UPDATE Commande SET statut = 'REMBOURSEE' WHERE idCommande = ?")) {
                    requete.setLong(1, idCommande);
                    requete.executeUpdate();
                }

                connexion.commit();
                return idRemboursement;
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    private void remettreStockApresRemboursement(Connection connexion, long idCommande)
            throws SQLException {
        List<OffreQuantite> lignes = lireOffresCommande(connexion, idCommande);
        for (OffreQuantite ligne : lignes) {
            try (PreparedStatement requete = connexion.prepareStatement(
                    "UPDATE Offre SET stockPhysique = stockPhysique + ?, version = version + 1 "
                    + "WHERE idOffre = ?")) {
                requete.setInt(1, ligne.quantite);
                requete.setLong(2, ligne.idOffre);
                requete.executeUpdate();
            }
            enregistrerMouvement(connexion, ligne.idOffre, "RETOUR", ligne.quantite);
        }
    }

    private void enregistrerMouvement(Connection connexion, long idOffre,
            String type, int quantite) throws SQLException {
        String sql = "INSERT INTO MouvementStock (typeMouvement, quantite, dateMouvement, idOffre) "
                + "VALUES (?, ?, NOW(), ?)";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setString(1, type);
            requete.setInt(2, quantite);
            requete.setLong(3, idOffre);
            requete.executeUpdate();
        }
    }

    // -----------------------------------------------------------------
    private void verifierCommandeEnAttente(Connection connexion, long idClient, long idCommande)
            throws SQLException {
        String sql = "SELECT idCommande FROM Commande WHERE idCommande = ? "
                + "AND idClient = ? AND statut = 'EN_ATTENTE' "
                + "AND dateCreation > DATE_SUB(NOW(), INTERVAL 15 MINUTE) FOR UPDATE";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idCommande);
            requete.setLong(2, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) {
                    throw new SQLException("Commande introuvable, déjà traitée ou expirée.");
                }
            }
        }
    }

    private List<OffreQuantite> lireOffresCommande(Connection connexion, long idCommande)
            throws SQLException {
        List<OffreQuantite> lignes = new ArrayList<>();
        String sql = "SELECT lc.idOffre, lc.quantite FROM LigneCommande lc "
                + "JOIN SousCommande sc ON sc.idSousCommande = lc.idSousCommande "
                + "WHERE sc.idCommande = ? ORDER BY lc.idOffre FOR UPDATE";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idCommande);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    lignes.add(new OffreQuantite(resultat.getLong("idOffre"),
                            resultat.getInt("quantite")));
                }
            }
        }
        return lignes;
    }

    // -----------------------------------------------------------------
    // Paiement simulé et remboursement complet
    // -----------------------------------------------------------------

    private static class OffreQuantite {
        long idOffre;
        int quantite;
        OffreQuantite(long idOffre, int quantite) {
            this.idOffre = idOffre;
            this.quantite = quantite;
        }
    }

    private long lireNouvelIdentifiant(PreparedStatement requete) throws SQLException {
        try (ResultSet resultat = requete.getGeneratedKeys()) {
            if (resultat.next()) {
                return resultat.getLong(1);
            }
        }
        throw new SQLException("La base de données n'a pas retourné d'identifiant.");
    }

}
