package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.LigneCommande;
import util.DBConnection;

/** Requêtes MySQL pour les paniers, les commandes et les adresses. */
public class CommandeDaoJdbc {

    // Commandes : panier vers commande multi-vendeurs
    // -----------------------------------------------------------------

    public long creerCommande(long idClient, long idAdresse) throws SQLException {
        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);

            try {
                verifierAdresse(connexion, idClient, idAdresse);
                List<LignePourCommande> lignes = lirePanierPourCommande(connexion, idClient);

                if (lignes.isEmpty()) {
                    throw new SQLException("Votre panier est vide.");
                }

                java.math.BigDecimal total = java.math.BigDecimal.ZERO;
                Map<Long, SousCommandeTemporaire> groupes = new LinkedHashMap<>();

                for (LignePourCommande ligne : lignes) {
                    if (!ligne.active || !"VALIDEE".equals(ligne.statutBoutique)) {
                        throw new SQLException("Une offre du panier n'est plus disponible.");
                    }
                    int disponible = ligne.stockPhysique - ligne.stockReserve;
                    if (ligne.quantite > disponible) {
                        throw new SQLException("Le stock est insuffisant pour l'offre "
                                + ligne.idOffre + ".");
                    }

                    java.math.BigDecimal montantLigne = ligne.prix.multiply(
                            java.math.BigDecimal.valueOf(ligne.quantite));
                    LigneCommande ligneCommande = new LigneCommande(
                            0, ligne.quantite, ligne.prix, ligne.tauxCommission);
                    java.math.BigDecimal commissionLigne = ligneCommande.commission();

                    total = total.add(montantLigne);
                    SousCommandeTemporaire groupe = groupes.get(ligne.idBoutique);
                    if (groupe == null) {
                        groupe = new SousCommandeTemporaire(ligne.idBoutique);
                        groupes.put(ligne.idBoutique, groupe);
                    }
                    groupe.lignes.add(ligne);
                    groupe.sousTotal = groupe.sousTotal.add(montantLigne);
                    groupe.commission = groupe.commission.add(commissionLigne);
                }

                long idCommande;
                String sqlCommande = "INSERT INTO Commande "
                        + "(dateCreation, statut, total, idClient, idAdresse) "
                        + "VALUES (NOW(), 'EN_ATTENTE', ?, ?, ?)";
                try (PreparedStatement requete = connexion.prepareStatement(
                        sqlCommande, Statement.RETURN_GENERATED_KEYS)) {
                    requete.setBigDecimal(1, total);
                    requete.setLong(2, idClient);
                    requete.setLong(3, idAdresse);
                    requete.executeUpdate();
                    idCommande = lireNouvelIdentifiant(requete);
                }

                for (SousCommandeTemporaire groupe : groupes.values()) {
                    long idSousCommande = creerSousCommande(connexion, idCommande, groupe);

                    for (LignePourCommande ligne : groupe.lignes) {
                        creerLigneCommande(connexion, idSousCommande, ligne);
                        reserverStock(connexion, ligne.idOffre, ligne.quantite);
                    }
                }

                viderPanier(connexion, idClient);
                connexion.commit();
                return idCommande;

            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    private void verifierAdresse(Connection connexion, long idClient, long idAdresse)
            throws SQLException {
        String sql = "SELECT idAdresse FROM Adresse WHERE idAdresse = ? AND idUtilisateur = ?";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idAdresse);
            requete.setLong(2, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) {
                    throw new SQLException("Cette adresse ne vous appartient pas.");
                }
            }
        }
    }

    private List<LignePourCommande> lirePanierPourCommande(Connection connexion, long idClient)
            throws SQLException {
        List<LignePourCommande> lignes = new ArrayList<>();
        String sql = "SELECT o.idOffre, o.idBoutique, o.prix, o.stockPhysique, "
                + "o.stockReserve, o.active, o.etat, lp.quantite, b.statut AS statutBoutique, "
                + "COALESCE(b.tauxCommission, c.tauxCommission, "
                + "(SELECT tauxCommissionDefaut FROM ParametrePlateforme ORDER BY idParametre LIMIT 1), 0.1000) AS taux "
                + "FROM Panier pa JOIN LignePanier lp ON lp.idPanier = pa.idPanier "
                + "JOIN Offre o ON o.idOffre = lp.idOffre "
                + "JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "JOIN Produit p ON p.idProduit = o.idProduit "
                + "JOIN Categorie c ON c.idCategorie = p.idCategorie "
                + "WHERE pa.idUtilisateur = ? ORDER BY o.idOffre FOR UPDATE";

        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    LignePourCommande ligne = new LignePourCommande();
                    ligne.idOffre = resultat.getLong("idOffre");
                    ligne.idBoutique = resultat.getLong("idBoutique");
                    ligne.prix = resultat.getBigDecimal("prix");
                    ligne.stockPhysique = resultat.getInt("stockPhysique");
                    ligne.stockReserve = resultat.getInt("stockReserve");
                    ligne.active = resultat.getBoolean("active");
                    ligne.quantite = resultat.getInt("quantite");
                    ligne.statutBoutique = resultat.getString("statutBoutique");
                    ligne.tauxCommission = resultat.getBigDecimal("taux");
                    lignes.add(ligne);
                }
            }
        }
        return lignes;
    }

    private long creerSousCommande(Connection connexion, long idCommande,
            SousCommandeTemporaire groupe) throws SQLException {
        String sql = "INSERT INTO SousCommande "
                + "(statut, sousTotal, commission, netVendeur, idCommande, idBoutique) "
                + "VALUES ('EN_ATTENTE', ?, ?, ?, ?, ?)";
        java.math.BigDecimal netVendeur = groupe.sousTotal.subtract(groupe.commission);

        try (PreparedStatement requete = connexion.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            requete.setBigDecimal(1, groupe.sousTotal);
            requete.setBigDecimal(2, groupe.commission);
            requete.setBigDecimal(3, netVendeur);
            requete.setLong(4, idCommande);
            requete.setLong(5, groupe.idBoutique);
            requete.executeUpdate();
            return lireNouvelIdentifiant(requete);
        }
    }

    private void creerLigneCommande(Connection connexion, long idSousCommande,
            LignePourCommande ligne) throws SQLException {
        String sql = "INSERT INTO LigneCommande "
                + "(quantite, prixUnitaire, tauxCommission, idSousCommande, idOffre) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setInt(1, ligne.quantite);
            requete.setBigDecimal(2, ligne.prix);
            requete.setBigDecimal(3, ligne.tauxCommission);
            requete.setLong(4, idSousCommande);
            requete.setLong(5, ligne.idOffre);
            requete.executeUpdate();
        }
    }

    private void reserverStock(Connection connexion, long idOffre, int quantite)
            throws SQLException {
        String sql = "UPDATE Offre SET stockReserve = stockReserve + ?, version = version + 1 "
                + "WHERE idOffre = ? AND active = TRUE "
                + "AND stockPhysique - stockReserve >= ?";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setInt(1, quantite);
            requete.setLong(2, idOffre);
            requete.setInt(3, quantite);
            if (requete.executeUpdate() != 1) {
                throw new SQLException("Le stock vient de changer. Réessayez.");
            }
        }
        enregistrerMouvement(connexion, idOffre, "RESERVATION", quantite);
    }

    private void viderPanier(Connection connexion, long idClient) throws SQLException {
        String sql = "DELETE lp FROM LignePanier lp "
                + "JOIN Panier p ON p.idPanier = lp.idPanier WHERE p.idUtilisateur = ?";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idClient);
            requete.executeUpdate();
        }
    }

    // -----------------------------------------------------------------
    // Annulation et expiration des commandes
    // -----------------------------------------------------------------

    /** Retourne le statut d'une commande appartenant au client connecté. */
    public String statutCommande(long idClient, long idCommande) throws SQLException {
        String sql = "SELECT statut FROM Commande WHERE idCommande = ? AND idClient = ?";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idCommande);
            requete.setLong(2, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                if (resultat.next()) {
                    return resultat.getString("statut");
                }
            }
        }
        throw new SQLException("Commande introuvable.");
    }

    public void annulerCommande(long idClient, long idCommande) throws SQLException {
        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                verifierCommandeEnAttente(connexion, idClient, idCommande);
                libererReservationCommande(connexion, idCommande, "ANNULEE");
                connexion.commit();
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public int expirerCommandes() throws SQLException {
        int nombre = 0;
        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                List<Long> commandes = new ArrayList<>();
                String sql = "SELECT idCommande FROM Commande "
                        + "WHERE statut = 'EN_ATTENTE' "
                        + "AND dateCreation <= DATE_SUB(NOW(), INTERVAL 15 MINUTE) "
                        + "FOR UPDATE";
                try (PreparedStatement requete = connexion.prepareStatement(sql);
                     ResultSet resultat = requete.executeQuery()) {
                    while (resultat.next()) {
                        commandes.add(resultat.getLong("idCommande"));
                    }
                }

                for (Long idCommande : commandes) {
                    libererReservationCommande(connexion, idCommande, "EXPIREE");
                    nombre++;
                }

                connexion.commit();
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
        return nombre;
    }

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

    private void libererReservationCommande(Connection connexion, long idCommande, String statutFinal)
            throws SQLException {
        List<OffreQuantite> lignes = lireOffresCommande(connexion, idCommande);
        for (OffreQuantite ligne : lignes) {
            String sql = "UPDATE Offre SET stockReserve = stockReserve - ?, "
                    + "version = version + 1 WHERE idOffre = ? AND stockReserve >= ?";
            try (PreparedStatement requete = connexion.prepareStatement(sql)) {
                requete.setInt(1, ligne.quantite);
                requete.setLong(2, ligne.idOffre);
                requete.setInt(3, ligne.quantite);
                if (requete.executeUpdate() != 1) {
                    throw new SQLException("Impossible de libérer le stock réservé.");
                }
            }
            enregistrerMouvement(connexion, ligne.idOffre, "LIBERATION", ligne.quantite);
        }

        restaurerPanier(connexion, idCommande);

        try (PreparedStatement requete = connexion.prepareStatement(
                "UPDATE SousCommande SET statut = ? WHERE idCommande = ?")) {
            requete.setString(1, statutFinal);
            requete.setLong(2, idCommande);
            requete.executeUpdate();
        }
        try (PreparedStatement requete = connexion.prepareStatement(
                "UPDATE Commande SET statut = ? WHERE idCommande = ?")) {
            requete.setString(1, statutFinal);
            requete.setLong(2, idCommande);
            requete.executeUpdate();
        }
    }

    private void restaurerPanier(Connection connexion, long idCommande) throws SQLException {
        long idClient;
        try (PreparedStatement requete = connexion.prepareStatement(
                "SELECT idClient FROM Commande WHERE idCommande = ?")) {
            requete.setLong(1, idCommande);
            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) {
                    throw new SQLException("Commande introuvable.");
                }
                idClient = resultat.getLong("idClient");
            }
        }

        long idPanier = -1;
        try (PreparedStatement requete = connexion.prepareStatement(
                "SELECT idPanier FROM Panier WHERE idUtilisateur = ? FOR UPDATE")) {
            requete.setLong(1, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                if (resultat.next()) {
                    idPanier = resultat.getLong("idPanier");
                }
            }
        }

        if (idPanier < 0) {
            try (PreparedStatement requete = connexion.prepareStatement(
                    "INSERT INTO Panier (idUtilisateur) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                requete.setLong(1, idClient);
                requete.executeUpdate();
                idPanier = lireNouvelIdentifiant(requete);
            }
        }

        String sql = "INSERT INTO LignePanier (idPanier, idOffre, quantite) "
                + "SELECT ?, lc.idOffre, lc.quantite FROM LigneCommande lc "
                + "JOIN SousCommande sc ON sc.idSousCommande = lc.idSousCommande "
                + "WHERE sc.idCommande = ? "
                + "ON DUPLICATE KEY UPDATE quantite = quantite + VALUES(quantite)";
        try (PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idPanier);
            requete.setLong(2, idCommande);
            requete.executeUpdate();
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
    // Commandes visibles par le client ou le vendeur
    // -----------------------------------------------------------------

    public long creerAdresse(long idClient, String rue, String ville) throws SQLException {
        if (rue == null || rue.isBlank() || ville == null || ville.isBlank()) {
            throw new IllegalArgumentException("La rue et la ville sont obligatoires.");
        }

        try (Connection connexion = DBConnection.getConnection()) {
            connexion.setAutoCommit(false);
            try {
                boolean adresseParDefaut = true;
                try (PreparedStatement requete = connexion.prepareStatement(
                        "SELECT idAdresse FROM Adresse WHERE idUtilisateur = ? LIMIT 1 FOR UPDATE")) {
                    requete.setLong(1, idClient);
                    try (ResultSet resultat = requete.executeQuery()) {
                        adresseParDefaut = !resultat.next();
                    }
                }

                String sql = "INSERT INTO Adresse (rue, ville, parDefaut, idUtilisateur) "
                        + "VALUES (?, ?, ?, ?)";
                try (PreparedStatement requete = connexion.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {
                    requete.setString(1, rue.trim());
                    requete.setString(2, ville.trim());
                    requete.setBoolean(3, adresseParDefaut);
                    requete.setLong(4, idClient);
                    requete.executeUpdate();
                    long idAdresse = lireNouvelIdentifiant(requete);
                    connexion.commit();
                    return idAdresse;
                }
            } catch (SQLException | RuntimeException e) {
                connexion.rollback();
                throw e;
            }
        }
    }

    public List<String> adressesClient(long idClient) throws SQLException {
        List<String> adresses = new ArrayList<>();
        String sql = "SELECT idAdresse, rue, ville, parDefaut FROM Adresse "
                + "WHERE idUtilisateur = ? ORDER BY parDefaut DESC, idAdresse";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    String defaut = resultat.getBoolean("parDefaut") ? " (par défaut)" : "";
                    adresses.add("Adresse " + resultat.getLong("idAdresse") + " - "
                            + resultat.getString("rue") + ", "
                            + resultat.getString("ville") + defaut);
                }
            }
        }
        return adresses;
    }

    public List<String> commandesClient(long idClient) throws SQLException {
        List<String> commandes = new ArrayList<>();
        String sql = "SELECT idCommande, dateCreation, statut, total FROM Commande "
                + "WHERE idClient = ? ORDER BY idCommande DESC";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    commandes.add("Commande " + resultat.getLong("idCommande") + " | "
                            + resultat.getTimestamp("dateCreation") + " | "
                            + resultat.getString("statut") + " | "
                            + resultat.getBigDecimal("total") + " FCFA");
                }
            }
        }
        return commandes;
    }

    public List<String> commandesVendeur(long idVendeur) throws SQLException {
        List<String> commandes = new ArrayList<>();
        String sql = "SELECT sc.idSousCommande, sc.idCommande, sc.statut, sc.sousTotal, "
                + "sc.commission, sc.netVendeur FROM SousCommande sc "
                + "JOIN Boutique b ON b.idBoutique = sc.idBoutique "
                + "WHERE b.idUtilisateur = ? ORDER BY sc.idSousCommande DESC";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            requete.setLong(1, idVendeur);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    commandes.add("Sous-commande " + resultat.getLong("idSousCommande")
                            + " (commande " + resultat.getLong("idCommande") + ") | "
                            + resultat.getString("statut") + " | total "
                            + resultat.getBigDecimal("sousTotal") + " FCFA | commission "
                            + resultat.getBigDecimal("commission") + " FCFA | à reverser "
                            + resultat.getBigDecimal("netVendeur") + " FCFA");
                }
            }
        }
        return commandes;
    }

    /** Détails lisibles d'une commande appartenant au client connecté. */
    public List<String> detailsCommandeClient(long idClient, long idCommande) throws SQLException {
        List<String> lignes = new ArrayList<>();
        String entete = "SELECT c.idCommande, c.dateCreation, c.statut, c.total, "
                + "u.nom, a.rue, a.ville FROM Commande c "
                + "JOIN Utilisateur u ON u.idUtilisateur = c.idClient "
                + "JOIN Adresse a ON a.idAdresse = c.idAdresse "
                + "WHERE c.idCommande = ? AND c.idClient = ?";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(entete)) {
            requete.setLong(1, idCommande);
            requete.setLong(2, idClient);
            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) throw new SQLException("Commande introuvable.");
                lignes.add("Commande n° " + resultat.getLong("idCommande"));
                lignes.add("Date : " + resultat.getTimestamp("dateCreation"));
                lignes.add("Statut : " + resultat.getString("statut"));
                lignes.add("Client : " + resultat.getString("nom"));
                lignes.add("Livraison : " + resultat.getString("rue") + ", " + resultat.getString("ville"));
                lignes.add("Total : " + resultat.getBigDecimal("total") + " FCFA");
            }
        }
        String details = "SELECT p.nom, b.nom AS boutique, lc.quantite, lc.prixUnitaire "
                + "FROM LigneCommande lc JOIN SousCommande sc ON sc.idSousCommande = lc.idSousCommande "
                + "JOIN Offre o ON o.idOffre = lc.idOffre JOIN Produit p ON p.idProduit = o.idProduit "
                + "JOIN Boutique b ON b.idBoutique = sc.idBoutique WHERE sc.idCommande = ? "
                + "ORDER BY b.nom, p.nom";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(details)) {
            requete.setLong(1, idCommande);
            try (ResultSet resultat = requete.executeQuery()) {
                lignes.add(""); lignes.add("ARTICLES");
                while (resultat.next()) {
                    lignes.add(resultat.getString("nom") + " | boutique "
                            + resultat.getString("boutique") + " | quantité "
                            + resultat.getInt("quantite") + " | prix unitaire "
                            + resultat.getBigDecimal("prixUnitaire") + " FCFA");
                }
            }
        }
        return lignes;
    }

    /** Détails d'une sous-commande appartenant à la boutique du vendeur connecté. */
    public List<String> detailsSousCommandeVendeur(long idVendeur, long idSousCommande)
            throws SQLException {
        List<String> lignes = new ArrayList<>();
        String entete = "SELECT sc.idSousCommande, sc.idCommande, sc.statut, sc.sousTotal, "
                + "sc.commission, sc.netVendeur, b.nom AS boutique FROM SousCommande sc "
                + "JOIN Boutique b ON b.idBoutique = sc.idBoutique "
                + "WHERE sc.idSousCommande = ? AND b.idUtilisateur = ?";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(entete)) {
            requete.setLong(1, idSousCommande);
            requete.setLong(2, idVendeur);
            try (ResultSet resultat = requete.executeQuery()) {
                if (!resultat.next()) throw new SQLException("Sous-commande introuvable.");
                lignes.add("Sous-commande n° " + resultat.getLong("idSousCommande"));
                lignes.add("Commande principale n° " + resultat.getLong("idCommande"));
                lignes.add("Boutique : " + resultat.getString("boutique"));
                lignes.add("Statut : " + resultat.getString("statut"));
                lignes.add("Total : " + resultat.getBigDecimal("sousTotal") + " FCFA");
                lignes.add("Commission : " + resultat.getBigDecimal("commission") + " FCFA");
                lignes.add("Net vendeur : " + resultat.getBigDecimal("netVendeur") + " FCFA");
            }
        }
        String details = "SELECT p.nom, lc.quantite, lc.prixUnitaire FROM LigneCommande lc "
                + "JOIN Offre o ON o.idOffre = lc.idOffre JOIN Produit p ON p.idProduit = o.idProduit "
                + "WHERE lc.idSousCommande = ? ORDER BY p.nom";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(details)) {
            requete.setLong(1, idSousCommande);
            try (ResultSet resultat = requete.executeQuery()) {
                lignes.add(""); lignes.add("ARTICLES");
                while (resultat.next()) {
                    lignes.add(resultat.getString("nom") + " | quantité "
                            + resultat.getInt("quantite") + " | prix unitaire "
                            + resultat.getBigDecimal("prixUnitaire") + " FCFA");
                }
            }
        }
        return lignes;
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

    // Petites classes utilisées pour préparer une commande
    // -----------------------------------------------------------------

    private static class LignePourCommande {
        long idOffre;
        long idBoutique;
        int quantite;
        int stockPhysique;
        int stockReserve;
        boolean active;
        String statutBoutique;
        java.math.BigDecimal prix;
        java.math.BigDecimal tauxCommission;
    }

    private static class SousCommandeTemporaire {
        long idBoutique;
        java.math.BigDecimal sousTotal = java.math.BigDecimal.ZERO;
        java.math.BigDecimal commission = java.math.BigDecimal.ZERO;
        List<LignePourCommande> lignes = new ArrayList<>();

        SousCommandeTemporaire(long idBoutique) {
            this.idBoutique = idBoutique;
        }
    }

    private static class OffreQuantite {
        long idOffre;
        int quantite;

        OffreQuantite(long idOffre, int quantite) {
            this.idOffre = idOffre;
            this.quantite = quantite;
        }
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
