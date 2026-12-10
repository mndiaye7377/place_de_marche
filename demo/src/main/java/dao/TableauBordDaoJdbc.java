package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import util.DBConnection;

/** Requêtes simples pour les tableaux de bord. */
public class TableauBordDaoJdbc {

    public List<String> tableauVendeur(long idVendeur) throws SQLException {
        List<String> lignes = new ArrayList<>();
        try (Connection connexion = DBConnection.getConnection()) {
            lignes.add("SOUS-COMMANDES À TRAITER");
            String commandes = "SELECT sc.idSousCommande, sc.statut, sc.sousTotal "
                    + "FROM SousCommande sc JOIN Boutique b ON b.idBoutique = sc.idBoutique "
                    + "WHERE b.idUtilisateur = ? AND sc.statut IN ('CONFIRMEE','EN_PREPARATION') "
                    + "ORDER BY sc.idSousCommande DESC";
            try (PreparedStatement requete = connexion.prepareStatement(commandes)) {
                requete.setLong(1, idVendeur);
                try (ResultSet resultat = requete.executeQuery()) {
                    while (resultat.next()) lignes.add("Sous-commande "
                            + resultat.getLong("idSousCommande") + " | "
                            + resultat.getString("statut") + " | "
                            + resultat.getBigDecimal("sousTotal") + " FCFA");
                }
            }
            lignes.add("");
            lignes.add("OFFRES SOUS LE SEUIL D'ALERTE");
            String stock = "SELECT o.idOffre, p.nom, o.stockPhysique - o.stockReserve AS disponible, "
                    + "o.seuilAlerte FROM Offre o JOIN Produit p ON p.idProduit = o.idProduit "
                    + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                    + "WHERE b.idUtilisateur = ? AND o.active = TRUE "
                    + "AND o.stockPhysique - o.stockReserve <= o.seuilAlerte ORDER BY p.nom";
            try (PreparedStatement requete = connexion.prepareStatement(stock)) {
                requete.setLong(1, idVendeur);
                try (ResultSet resultat = requete.executeQuery()) {
                    while (resultat.next()) lignes.add("Offre " + resultat.getLong("idOffre")
                            + " | " + resultat.getString("nom") + " | disponible "
                            + resultat.getInt("disponible") + " | seuil "
                            + resultat.getInt("seuilAlerte"));
                }
            }
            lignes.add("");
            lignes.add("CHIFFRE D'AFFAIRES DU MOIS");
            String ca = "SELECT COALESCE(SUM(sc.sousTotal),0) AS brut, "
                    + "COALESCE(SUM(sc.commission),0) AS commission, "
                    + "COALESCE(SUM(sc.netVendeur),0) AS net "
                    + "FROM SousCommande sc JOIN Boutique b ON b.idBoutique = sc.idBoutique "
                    + "JOIN Commande c ON c.idCommande = sc.idCommande "
                    + "WHERE b.idUtilisateur = ? AND c.dateCreation >= DATE_FORMAT(CURDATE(), '%Y-%m-01') "
                    + "AND sc.statut NOT IN ('ANNULEE','EXPIREE','REMBOURSEE')";
            try (PreparedStatement requete = connexion.prepareStatement(ca)) {
                requete.setLong(1, idVendeur);
                try (ResultSet resultat = requete.executeQuery()) {
                    if (resultat.next()) {
                        lignes.add("Ventes brutes : " + resultat.getBigDecimal("brut") + " FCFA");
                        lignes.add("Commissions : " + resultat.getBigDecimal("commission") + " FCFA");
                        lignes.add("Net vendeur : " + resultat.getBigDecimal("net") + " FCFA");
                    }
                }
            }
        }
        return lignes;
    }

    public List<String> tableauAdministrateur() throws SQLException {
        List<String> lignes = new ArrayList<>();
        try (Connection connexion = DBConnection.getConnection()) {
            String boutiques = "SELECT COUNT(*) FROM Boutique WHERE statut = 'EN_ATTENTE'";
            try (PreparedStatement requete = connexion.prepareStatement(boutiques);
                 ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                lignes.add("Boutiques à valider : " + resultat.getInt(1));
            }
            String commissions = "SELECT COALESCE(SUM(sc.commission),0) FROM SousCommande sc "
                    + "JOIN Commande c ON c.idCommande = sc.idCommande "
                    + "WHERE c.statut IN ('PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE')";
            try (PreparedStatement requete = connexion.prepareStatement(commissions);
                 ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                lignes.add("Commissions perçues : " + resultat.getBigDecimal(1) + " FCFA");
            }
        }
        return lignes;
    }

    public List<String> etiquetteExpedition(long idVendeur, long idSousCommande)
            throws SQLException {
        List<String> lignes = new ArrayList<>();
        String sql = "SELECT sc.idSousCommande, b.nom AS boutique, e.transporteur, e.numeroSuivi, "
                + "u.nom AS client, a.rue, a.ville FROM SousCommande sc "
                + "JOIN Boutique b ON b.idBoutique = sc.idBoutique "
                + "JOIN Commande c ON c.idCommande = sc.idCommande "
                + "JOIN Utilisateur u ON u.idUtilisateur = c.idClient "
                + "JOIN Adresse a ON a.idAdresse = c.idAdresse "
                + "JOIN Expedition e ON e.idSousCommande = sc.idSousCommande "
                + "WHERE sc.idSousCommande = ? AND b.idUtilisateur = ?";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idSousCommande);
            requete.setLong(2, idVendeur);
            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) throw new SQLException("Expédition introuvable.");
                lignes.add("ÉTIQUETTE D'EXPÉDITION");
                lignes.add("Sous-commande : " + resultat.getLong("idSousCommande"));
                lignes.add("Boutique : " + resultat.getString("boutique"));
                lignes.add("Destinataire : " + resultat.getString("client"));
                lignes.add("Adresse : " + resultat.getString("rue") + ", " + resultat.getString("ville"));
                lignes.add("Transporteur : " + resultat.getString("transporteur"));
                lignes.add("Numéro de suivi : " + resultat.getString("numeroSuivi"));
            }
        }
        return lignes;
    }

    public List<String> releveVendeur(long idVendeur, java.time.LocalDate debut,
            java.time.LocalDate fin) throws SQLException {
        List<String> lignes = new ArrayList<>();
        String sql = "SELECT sc.idSousCommande, c.dateCreation, sc.sousTotal, sc.commission, sc.netVendeur "
                + "FROM SousCommande sc JOIN Boutique b ON b.idBoutique = sc.idBoutique "
                + "JOIN Commande c ON c.idCommande = sc.idCommande "
                + "WHERE b.idUtilisateur = ? AND c.dateCreation >= ? AND c.dateCreation < ? "
                + "AND sc.statut NOT IN ('ANNULEE','EXPIREE','REMBOURSEE') ORDER BY c.dateCreation";
        BigDecimal brut = BigDecimal.ZERO, commissions = BigDecimal.ZERO, net = BigDecimal.ZERO;
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idVendeur);
            requete.setDate(2, java.sql.Date.valueOf(debut));
            requete.setDate(3, java.sql.Date.valueOf(fin.plusDays(1)));
            try (ResultSet resultat = requete.executeQuery()) {
                lignes.add("RELEVÉ VENDEUR DU " + debut + " AU " + fin);
                while (resultat.next()) {
                    BigDecimal sousTotal = resultat.getBigDecimal("sousTotal");
                    BigDecimal commission = resultat.getBigDecimal("commission");
                    BigDecimal montantNet = resultat.getBigDecimal("netVendeur");
                    brut = brut.add(sousTotal);
                    commissions = commissions.add(commission);
                    net = net.add(montantNet);
                    lignes.add("Sous-commande " + resultat.getLong("idSousCommande") + " | "
                            + resultat.getTimestamp("dateCreation") + " | brut " + sousTotal
                            + " | commission " + commission + " | net " + montantNet + " FCFA");
                }
            }
        }
        lignes.add("");
        lignes.add("TOTAL BRUT : " + brut + " FCFA");
        lignes.add("TOTAL COMMISSIONS : " + commissions + " FCFA");
        lignes.add("TOTAL NET À REVERSER : " + net + " FCFA");
        return lignes;
    }
}
