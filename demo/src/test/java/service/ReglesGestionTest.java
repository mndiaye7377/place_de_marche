package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import model.Boutique;
import model.Etat;
import model.Offre;
import model.Role;
import model.StatutBoutique;
import model.TypeEvenement;
import model.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import util.DBConnection;
import util.PasswordUtil;

/**
 * Tests d'intégration des RG-01 à RG-15.
 *
 * ATTENTION : lancer cette classe uniquement sur une base MySQL de test vide,
 * jamais sur la base utilisée par les vrais clients.
 */
class ReglesGestionTest {
    private Utilisateur client;
    private Utilisateur vendeur;
    private Utilisateur administrateur;
    private long idCategorie;
    private long idBoutique;
    private long idProduit;
    private long idOffre;
    private long idAdresse;
    private String suffixe;

    @BeforeEach
    void preparerDonnees() throws SQLException {
        suffixe = UUID.randomUUID().toString().replace("-", "");
        client = creerUtilisateur(Role.CLIENT);
        vendeur = creerUtilisateur(Role.VENDEUR);
        administrateur = creerUtilisateur(Role.ADMIN);
        idCategorie = creerCategorie(new BigDecimal("0.0500"));
        idBoutique = creerBoutique(vendeur, "VALIDEE", new BigDecimal("0.0300"));
        idProduit = creerProduit(idCategorie);
        idOffre = creerOffre(idBoutique, idProduit, 20, new BigDecimal("100.00"));
        idAdresse = creerAdresse(client);
    }

    @Test
    @DisplayName("RG-01 : une boutique en attente ne publie pas ; une boutique suspendue désactive ses offres")
    void rg01BoutiqueControlePublication() throws Exception {
        Utilisateur vendeurEnAttente = creerUtilisateur(Role.VENDEUR);
        long boutiqueEnAttente = creerBoutique(vendeurEnAttente, "EN_ATTENTE", null);
        Offre offre = nouvelleOffre(boutiqueEnAttente, idProduit);
        assertThrows(SQLException.class, () -> new OffreService().publier(vendeurEnAttente, offre));

        new BoutiqueService().validerOuSuspendre(
                administrateur, idBoutique, StatutBoutique.SUSPENDUE);
        assertFalse(requeteBooleenne("SELECT active FROM Offre WHERE idOffre = ?", idOffre));
    }

    @Test
    @DisplayName("RG-02 : une boutique ne peut pas publier deux offres du même produit et état")
    void rg02OffreUniqueParBoutiqueProduitEtat() throws Exception {
        Offre offreDupliquee = nouvelleOffre(idBoutique, idProduit);
        assertThrows(SQLException.class,
                () -> new OffreService().publier(vendeur, offreDupliquee));
    }

    @Test
    @DisplayName("RG-03 : le stock réservé ne dépasse jamais le stock physique")
    void rg03StockDisponibleNeDevientPasNegatif() throws Exception {
        Offre offre = new Offre();
        offre.setStockPhysique(5);
        offre.setStockReserve(2);
        assertEquals(3, offre.getStockDisponible());
        assertThrows(SQLException.class, () -> executer(
                "UPDATE Offre SET stockReserve = stockPhysique + 1 WHERE idOffre = ?", idOffre));
    }

    @Test
    @DisplayName("RG-04 : le panier refuse une quantité supérieure au stock disponible")
    void rg04PanierRespecteStockDisponible() throws Exception {
        executer("UPDATE Offre SET stockPhysique = 5 WHERE idOffre = ?", idOffre);
        PanierService panier = new PanierService();
        panier.ajouter(client, idOffre, 4);
        assertThrows(SQLException.class, () -> panier.ajouter(client, idOffre, 2));
        assertEquals(4L, requeteLong(
                "SELECT quantite FROM LignePanier lp JOIN Panier p ON p.idPanier = lp.idPanier "
                        + "WHERE p.idUtilisateur = ? AND lp.idOffre = ?",
                client.getId(), idOffre));
    }

    @Test
    @DisplayName("RG-05 : le prix d'une ligne de commande reste celui du passage de commande")
    void rg05PrixHistoriqueConserve() throws Exception {
        long commande = commander(client, idAdresse, idOffre, 2);
        executer("UPDATE Offre SET prix = 999.00 WHERE idOffre = ?", idOffre);
        BigDecimal prixConserve = requeteDecimal(
                "SELECT lc.prixUnitaire FROM LigneCommande lc JOIN SousCommande sc "
                        + "ON sc.idSousCommande = lc.idSousCommande WHERE sc.idCommande = ?",
                commande);
        assertEquals(0, new BigDecimal("100.00").compareTo(prixConserve));
    }

    @Test
    @DisplayName("RG-06 : une commande non payée expire après quinze minutes et libère la réservation")
    void rg06ExpirationLibereStock() throws Exception {
        long commande = commander(client, idAdresse, idOffre, 3);
        executer("UPDATE Commande SET dateCreation = DATE_SUB(NOW(), INTERVAL 16 MINUTE) "
                + "WHERE idCommande = ?", commande);
        new CommandeService().expirerCommandes();
        assertEquals("EXPIREE", requeteTexte(
                "SELECT statut FROM Commande WHERE idCommande = ?", commande));
        assertEquals(0L, requeteLong(
                "SELECT stockReserve FROM Offre WHERE idOffre = ?", idOffre));
    }

    @Test
    @DisplayName("RG-07 : deux clients ne peuvent pas réserver simultanément la dernière unité")
    void rg07UneSeuleReservationPourDerniereUnite() throws Exception {
        executer("UPDATE Offre SET stockPhysique = 1, stockReserve = 0 WHERE idOffre = ?", idOffre);
        Utilisateur autreClient = creerUtilisateur(Role.CLIENT);
        long autreAdresse = creerAdresse(autreClient);
        new PanierService().ajouter(client, idOffre, 1);
        new PanierService().ajouter(autreClient, idOffre, 1);

        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService equipe = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> premier = equipe.submit(() -> tenterCommande(depart, client, idAdresse));
            Future<Boolean> second = equipe.submit(() -> tenterCommande(depart, autreClient, autreAdresse));
            depart.countDown();
            int commandesReussies = (premier.get() ? 1 : 0) + (second.get() ? 1 : 0);
            assertEquals(1, commandesReussies);
            assertEquals(1L, requeteLong(
                    "SELECT stockReserve FROM Offre WHERE idOffre = ?", idOffre));
        } finally {
            equipe.shutdownNow();
        }
    }

    @Test
    @DisplayName("RG-08 : taux vendeur prioritaire, puis catégorie, puis plateforme")
    void rg08PrioriteTauxCommission() throws Exception {
        long commandeVendeur = commander(client, idAdresse, idOffre, 1);
        assertTauxCommande(commandeVendeur, "0.0300");

        executer("UPDATE Boutique SET tauxCommission = NULL WHERE idBoutique = ?", idBoutique);
        long commandeCategorie = commander(client, idAdresse, idOffre, 1);
        assertTauxCommande(commandeCategorie, "0.0500");

        executer("UPDATE Categorie SET tauxCommission = NULL WHERE idCategorie = ?", idCategorie);
        executer("UPDATE ParametrePlateforme SET tauxCommissionDefaut = 0.0900");
        long commandePlateforme = commander(client, idAdresse, idOffre, 1);
        assertTauxCommande(commandePlateforme, "0.0900");
    }

    @Test
    @DisplayName("RG-09 : commission et net vendeur sont calculés en BigDecimal")
    void rg09CalculCommissionEtNetVendeur() throws Exception {
        long commande = commander(client, idAdresse, idOffre, 2);
        BigDecimal commission = requeteDecimal(
                "SELECT commission FROM SousCommande WHERE idCommande = ?", commande);
        BigDecimal net = requeteDecimal(
                "SELECT netVendeur FROM SousCommande WHERE idCommande = ?", commande);
        assertEquals(0, new BigDecimal("6.00").compareTo(commission));
        assertEquals(0, new BigDecimal("194.00").compareTo(net));
    }

    @Test
    @DisplayName("RG-10 : confirmer deux fois la même transaction ne débite le stock qu'une fois")
    void rg10PaiementIdempotent() throws Exception {
        long commande = commander(client, idAdresse, idOffre, 1);
        String transaction = "TEST-" + suffixe;
        PaiementService paiement = new PaiementService();
        paiement.payer(client, commande, true, transaction);
        paiement.payer(client, commande, true, transaction);

        assertEquals(1L, requeteLong(
                "SELECT COUNT(*) FROM Paiement WHERE idTransaction = ?", transaction));
        assertEquals(19L, requeteLong(
                "SELECT stockPhysique FROM Offre WHERE idOffre = ?", idOffre));
        assertEquals(0L, requeteLong(
                "SELECT stockReserve FROM Offre WHERE idOffre = ?", idOffre));
    }

    @Test
    @DisplayName("RG-11 : annulation payée rembourse avant expédition et est refusée après expédition")
    void rg11AnnulationEtRemboursement() throws Exception {
        long commandeRemboursee = commander(client, idAdresse, idOffre, 1);
        new PaiementService().payer(client, commandeRemboursee, true);
        new CommandeService().annuler(client, commandeRemboursee);
        assertEquals("REMBOURSEE", requeteTexte(
                "SELECT statut FROM Commande WHERE idCommande = ?", commandeRemboursee));
        assertEquals(20L, requeteLong(
                "SELECT stockPhysique FROM Offre WHERE idOffre = ?", idOffre));

        long commandeExpediee = commander(client, idAdresse, idOffre, 1);
        new PaiementService().payer(client, commandeExpediee, true);
        long sousCommande = premiereSousCommande(commandeExpediee);
        new ExpeditionService().creerExpedition(vendeur, sousCommande, "Test", "TRACK-" + suffixe);
        new ExpeditionService().mettreAJourSuivi(vendeur, sousCommande, TypeEvenement.EXPEDIEE);
        assertThrows(SQLException.class,
                () -> new CommandeService().annuler(client, commandeExpediee));
    }

    @Test
    @DisplayName("RG-12 : la commande devient livrée uniquement lorsque toutes les sous-commandes le sont")
    void rg12LivraisonMultiVendeurs() throws Exception {
        Utilisateur autreVendeur = creerUtilisateur(Role.VENDEUR);
        long autreBoutique = creerBoutique(autreVendeur, "VALIDEE", null);
        long autreOffre = creerOffre(autreBoutique, idProduit, 10, new BigDecimal("100.00"));
        PanierService panier = new PanierService();
        panier.ajouter(client, idOffre, 1);
        panier.ajouter(client, autreOffre, 1);
        long commande = new CommandeService().creerCommande(client, idAdresse);
        new PaiementService().payer(client, commande, true);

        List<Long> sousCommandes = sousCommandes(commande);
        assertEquals(2, sousCommandes.size());
        ExpeditionService expedition = new ExpeditionService();
        long scVendeur1 = sousCommandeBoutique(sousCommandes, idBoutique);
        long scVendeur2 = sousCommandeBoutique(sousCommandes, autreBoutique);
        expedition.creerExpedition(vendeur, scVendeur1, "Test", "A-" + suffixe);
        expedition.creerExpedition(autreVendeur, scVendeur2, "Test", "B-" + suffixe);
        expedition.mettreAJourSuivi(vendeur, scVendeur1, TypeEvenement.EXPEDIEE);
        expedition.mettreAJourSuivi(vendeur, scVendeur1, TypeEvenement.LIVREE);
        assertEquals("EXPEDIEE", requeteTexte(
                "SELECT statut FROM Commande WHERE idCommande = ?", commande));
        expedition.mettreAJourSuivi(autreVendeur, scVendeur2, TypeEvenement.EXPEDIEE);
        expedition.mettreAJourSuivi(autreVendeur, scVendeur2, TypeEvenement.LIVREE);
        assertEquals("LIVREE", requeteTexte(
                "SELECT statut FROM Commande WHERE idCommande = ?", commande));
    }

    @Test
    @DisplayName("RG-13 : les états de suivi doivent respecter l'ordre prévu")
    void rg13TransitionsSuiviDansOrdre() throws Exception {
        long commande = commander(client, idAdresse, idOffre, 1);
        new PaiementService().payer(client, commande, true);
        long sousCommande = premiereSousCommande(commande);
        ExpeditionService expedition = new ExpeditionService();
        expedition.creerExpedition(vendeur, sousCommande, "Test", "C-" + suffixe);
        assertThrows(SQLException.class,
                () -> expedition.mettreAJourSuivi(vendeur, sousCommande, TypeEvenement.LIVREE));
        expedition.mettreAJourSuivi(vendeur, sousCommande, TypeEvenement.EXPEDIEE);
        expedition.mettreAJourSuivi(vendeur, sousCommande, TypeEvenement.EN_TRANSIT);
        expedition.mettreAJourSuivi(vendeur, sousCommande, TypeEvenement.LIVREE);
        assertEquals("LIVREE", requeteTexte(
                "SELECT statut FROM SousCommande WHERE idSousCommande = ?", sousCommande));
    }

    @Test
    @DisplayName("RG-14 : seul un achat livré peut être noté, une fois par ligne")
    void rg14AvisApresLivraisonUneSeuleFois() throws Exception {
        long commande = commander(client, idAdresse, idOffre, 1);
        new PaiementService().payer(client, commande, true);
        long sousCommande = premiereSousCommande(commande);
        AvisService avis = new AvisService();
        long idLigne = requeteLong(
                "SELECT idLigne FROM LigneCommande WHERE idSousCommande = ?", sousCommande);
        assertThrows(SQLException.class,
                () -> avis.deposer(client, idLigne, 5, "Trop tôt"));
        ExpeditionService expedition = new ExpeditionService();
        expedition.creerExpedition(vendeur, sousCommande, "Test", "D-" + suffixe);
        expedition.mettreAJourSuivi(vendeur, sousCommande, TypeEvenement.EXPEDIEE);
        expedition.mettreAJourSuivi(vendeur, sousCommande, TypeEvenement.LIVREE);
        avis.deposer(client, idLigne, 5, "Livraison reçue");
        assertThrows(SQLException.class,
                () -> avis.deposer(client, idLigne, 4, "Deuxième avis"));
    }

    @Test
    @DisplayName("RG-15 : mots de passe PBKDF2 salés et vendeur limité à ses ressources")
    void rg15SecuriteMotsDePasseEtVendeur() throws Exception {
        PasswordUtil.Hash hash1 = PasswordUtil.hash("motdepasse-test-1");
        PasswordUtil.Hash hash2 = PasswordUtil.hash("motdepasse-test-1");
        assertTrue(PasswordUtil.verify("motdepasse-test-1", hash1.getValeur(), hash1.getSel()));
        assertNotEquals(hash1.getSel(), hash2.getSel());
        assertNotEquals(hash1.getValeur(), hash2.getValeur());
        assertFalse(PasswordUtil.verify("mauvais-mot-de-passe", hash1.getValeur(), hash1.getSel()));

        Utilisateur autreVendeur = creerUtilisateur(Role.VENDEUR);
        assertTrue(new OffreService().mesOffres(autreVendeur).isEmpty());
        assertThrows(SQLException.class,
                () -> new OffreService().ajusterStock(autreVendeur, idOffre, 30));
        long commande = commander(client, idAdresse, idOffre, 1);
        long sousCommande = premiereSousCommande(commande);
        assertThrows(SQLException.class,
                () -> new CommandeService().detailsSousCommande(autreVendeur, sousCommande));
    }

    private boolean tenterCommande(CountDownLatch depart, Utilisateur utilisateur, long adresse)
            throws Exception {
        depart.await();
        try {
            new CommandeService().creerCommande(utilisateur, adresse);
            return true;
        } catch (SQLException e) {
            return false;
        }
    }

    private long commander(Utilisateur utilisateur, long adresse, long offre, int quantite)
            throws SQLException {
        new PanierService().ajouter(utilisateur, offre, quantite);
        return new CommandeService().creerCommande(utilisateur, adresse);
    }

    private void assertTauxCommande(long commande, String attendu) throws SQLException {
        BigDecimal taux = requeteDecimal(
                "SELECT lc.tauxCommission FROM LigneCommande lc JOIN SousCommande sc "
                        + "ON sc.idSousCommande = lc.idSousCommande WHERE sc.idCommande = ?",
                commande);
        assertEquals(0, new BigDecimal(attendu).compareTo(taux));
    }

    private Utilisateur creerUtilisateur(Role role) throws SQLException {
        String email = role.name().toLowerCase() + "-" + suffixe + "-" + UUID.randomUUID() + "@test.local";
        long id;
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(
                     "INSERT INTO Utilisateur (nom,email,motDePasseHash,sel,telephone,role) "
                             + "VALUES (?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            requete.setString(1, "Test " + role.name());
            requete.setString(2, email);
            requete.setString(3, "hachage-de-test");
            requete.setString(4, "sel-de-test");
            requete.setString(5, "0000000000");
            requete.setString(6, role.name());
            requete.executeUpdate();
            try (ResultSet resultat = requete.getGeneratedKeys()) {
                resultat.next();
                id = resultat.getLong(1);
            }
        }
        return new Utilisateur(id, "Test " + role.name(), email,
                "hachage-de-test", "sel-de-test", "0000000000", role);
    }

    private long creerCategorie(BigDecimal taux) throws SQLException {
        return inserer("INSERT INTO Categorie (nom,tauxCommission) VALUES (?,?)",
                "Categorie " + suffixe, taux);
    }

    private long creerBoutique(Utilisateur utilisateur, String statut, BigDecimal taux)
            throws SQLException {
        return inserer("INSERT INTO Boutique (nom,description,coordonneesReversement,statut,"
                        + "tauxCommission,idUtilisateur) VALUES (?,?,?,?,?,?)",
                "Boutique " + suffixe, "Test", "Compte test", statut, taux, utilisateur.getId());
    }

    private long creerProduit(long categorie) throws SQLException {
        return inserer("INSERT INTO Produit (nom,description,marque,idCategorie) VALUES (?,?,?,?)",
                "Produit " + suffixe, "Produit de test", "Marque test", categorie);
    }

    private long creerOffre(long boutique, long produit, int stock, BigDecimal prix)
            throws SQLException {
        return inserer("INSERT INTO Offre (prix,stockPhysique,stockReserve,seuilAlerte,etat,active,"
                        + "idProduit,idBoutique) VALUES (?,?,0,2,'NEUF',TRUE,?,?)",
                prix, stock, produit, boutique);
    }

    private long creerAdresse(Utilisateur utilisateur) throws SQLException {
        return inserer("INSERT INTO Adresse (rue,ville,parDefaut,idUtilisateur) VALUES (?,?,TRUE,?)",
                "Rue test", "Dakar", utilisateur.getId());
    }

    private long inserer(String sql, Object... valeurs) throws SQLException {
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < valeurs.length; i++) {
                requete.setObject(i + 1, valeurs[i]);
            }
            requete.executeUpdate();
            try (ResultSet resultat = requete.getGeneratedKeys()) {
                resultat.next();
                return resultat.getLong(1);
            }
        }
    }

    private Offre nouvelleOffre(long boutique, long produit) {
        Offre offre = new Offre();
        offre.setIdBoutique(boutique);
        offre.setIdProduit(produit);
        offre.setPrix(new BigDecimal("100.00"));
        offre.setStockPhysique(5);
        offre.setStockReserve(0);
        offre.setSeuilAlerte(1);
        offre.setEtat(Etat.NEUF);
        offre.setActive(true);
        return offre;
    }

    private void executer(String sql, Object... valeurs) throws SQLException {
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                requete.setObject(i + 1, valeurs[i]);
            }
            requete.executeUpdate();
        }
    }

    private long requeteLong(String sql, Object... valeurs) throws SQLException {
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                requete.setObject(i + 1, valeurs[i]);
            }
            try (ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                return resultat.getLong(1);
            }
        }
    }

    private BigDecimal requeteDecimal(String sql, Object... valeurs) throws SQLException {
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                requete.setObject(i + 1, valeurs[i]);
            }
            try (ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                return resultat.getBigDecimal(1);
            }
        }
    }

    private String requeteTexte(String sql, Object... valeurs) throws SQLException {
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                requete.setObject(i + 1, valeurs[i]);
            }
            try (ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                return resultat.getString(1);
            }
        }
    }

    private boolean requeteBooleenne(String sql, Object... valeurs) throws SQLException {
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql)) {
            for (int i = 0; i < valeurs.length; i++) {
                requete.setObject(i + 1, valeurs[i]);
            }
            try (ResultSet resultat = requete.executeQuery()) {
                resultat.next();
                return resultat.getBoolean(1);
            }
        }
    }

    private long premiereSousCommande(long commande) throws SQLException {
        return requeteLong("SELECT idSousCommande FROM SousCommande WHERE idCommande = ? "
                + "ORDER BY idSousCommande LIMIT 1", commande);
    }

    private List<Long> sousCommandes(long commande) throws SQLException {
        List<Long> ids = new ArrayList<>();
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(
                     "SELECT idSousCommande FROM SousCommande WHERE idCommande = ? ORDER BY idSousCommande")) {
            requete.setLong(1, commande);
            try (ResultSet resultat = requete.executeQuery()) {
                while (resultat.next()) {
                    ids.add(resultat.getLong(1));
                }
            }
        }
        return ids;
    }

    private long sousCommandeBoutique(List<Long> ids, long boutique) throws SQLException {
        for (Long id : ids) {
            if (requeteLong("SELECT idBoutique FROM SousCommande WHERE idSousCommande = ?", id)
                    == boutique) {
                return id;
            }
        }
        throw new SQLException("Sous-commande de la boutique introuvable.");
    }
}
