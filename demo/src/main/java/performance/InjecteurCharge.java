package performance;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import service.CatalogueService;
import service.CommandeService;
import service.PanierService;
import service.RechercheService;
import model.Role;
import model.Utilisateur;
import util.DBConnection;

/** Injecteur Java : 70 % recherche, 20 % fiche produit, 10 % passage de commande. */
public class InjecteurCharge {
    private static final int THREADS_PAR_DEFAUT = 100;
    private static final int DUREE_SECONDES_PAR_DEFAUT = 300;

    public static void main(String[] args) throws Exception {
        int nombreThreads = args.length >= 1 ? Integer.parseInt(args[0]) : THREADS_PAR_DEFAUT;
        int dureeSecondes = args.length >= 2 ? Integer.parseInt(args[1]) : DUREE_SECONDES_PAR_DEFAUT;
        if (nombreThreads < 1 || dureeSecondes < 1) {
            throw new IllegalArgumentException("Le nombre de threads et la durée doivent être positifs.");
        }

        List<ClientCharge> clients = chargerClients();
        List<Long> produits = chargerProduits();
        long idOffreCommande = chargerOffrePourCommandes();
        if (clients.size() < nombreThreads || produits.isEmpty()) {
            throw new SQLException("Le jeu de données est incomplet. Lancez d'abord GenerateurDonnees.");
        }

        System.out.println("Démarrage : " + nombreThreads + " threads pendant "
                + dureeSecondes + " secondes.");
        System.out.println("Répartition : 70 % recherche, 20 % fiche produit, 10 % commande.");

        Mesures recherche = new Mesures();
        Mesures fiche = new Mesures();
        Mesures commande = new Mesures();
        CountDownLatch depart = new CountDownLatch(1);
        CountDownLatch fin = new CountDownLatch(nombreThreads);
        ExecutorService executer = Executors.newFixedThreadPool(nombreThreads);
        long heureDebut = System.nanoTime();
        long heureFin = heureDebut + TimeUnit.SECONDS.toNanos(dureeSecondes);

        for (int i = 0; i < nombreThreads; i++) {
            final int numeroThread = i;
            executer.submit(() -> {
                try {
                    depart.await();
                    executerScenario(numeroThread, heureFin, clients, produits,
                            idOffreCommande, recherche, fiche, commande);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    fin.countDown();
                }
            });
        }

        depart.countDown();
        boolean termine = fin.await(dureeSecondes + 30L, TimeUnit.SECONDS);
        executer.shutdownNow();
        executer.awaitTermination(10, TimeUnit.SECONDS);
        if (!termine) {
            throw new SQLException("Tous les threads n'ont pas termine dans le delai autorise.");
        }

        long dureeReelle = System.nanoTime() - heureDebut;
        long totalOperations = recherche.succes.get() + recherche.erreurs.get()
                + fiche.succes.get() + fiche.erreurs.get()
                + commande.succes.get() + commande.erreurs.get();
        long totalErreurs = recherche.erreurs.get() + fiche.erreurs.get() + commande.erreurs.get();
        double tauxErreur = totalOperations == 0 ? 0 : totalErreurs * 100.0 / totalOperations;

        System.out.println();
        System.out.println("RÉSULTATS DE LA CAMPAGNE");
        afficherMesures("Recherche à facettes (70 %)", recherche);
        afficherMesures("Fiche produit (20 %)", fiche);
        afficherMesures("Passage de commande (10 %)", commande);
        System.out.printf("Total : %d opérations, %d erreurs, taux d'erreur %.2f %%\n",
                totalOperations, totalErreurs, tauxErreur);
        System.out.printf("Durée mesurée : %.1f secondes, débit moyen : %.2f opérations/s\n",
                dureeReelle / 1_000_000_000.0,
                totalOperations / (dureeReelle / 1_000_000_000.0));
    }

    private static void executerScenario(int numeroThread, long heureFin,
            List<ClientCharge> clients, List<Long> produits, long idOffreCommande,
            Mesures recherche, Mesures fiche, Mesures commande) {
        RechercheService serviceRecherche = new RechercheService();
        CatalogueService serviceCatalogue = new CatalogueService();
        PanierService servicePanier = new PanierService();
        CommandeService serviceCommande = new CommandeService();
        ClientCharge client = clients.get(numeroThread);
        int operation = 0;

        while (System.nanoTime() < heureFin) {
            int type = operation % 10;
            operation++;
            if (type < 7) {
                mesurer(recherche, () -> serviceRecherche.rechercherVisiteur(
                        "Produit performance", null, new BigDecimal("0"),
                        new BigDecimal("200000"), "NEUF", null, 0, 50));
            } else if (type < 9) {
                int index = (numeroThread + operation) % produits.size();
                long idProduit = produits.get(index);
                mesurer(fiche, () -> serviceCatalogue.consulterProduit(idProduit));
            } else {
                mesurer(commande, () -> {
                    servicePanier.ajouter(client.utilisateur, idOffreCommande, 1);
                    serviceCommande.creerCommande(client.utilisateur, client.idAdresse);
                });
            }
        }
    }

    private static void mesurer(Mesures mesures, Operation operation) {
        long debut = System.nanoTime();
        try {
            operation.executer();
            mesures.succes.incrementAndGet();
        } catch (Exception e) {
            long numero = mesures.erreurs.incrementAndGet();
            if (numero <= 5) {
                System.err.println("Erreur de charge : " + e.getMessage());
            }
        } finally {
            mesures.durees.add(System.nanoTime() - debut);
        }
    }

    private static List<ClientCharge> chargerClients() throws SQLException {
        List<ClientCharge> clients = new ArrayList<>();
        String sql = "SELECT u.idUtilisateur, u.nom, u.email, a.idAdresse "
                + "FROM Utilisateur u JOIN Adresse a ON a.idUtilisateur = u.idUtilisateur "
                + "WHERE u.email LIKE 'perf_client_%@load.test' ORDER BY u.idUtilisateur";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {
            while (resultat.next()) {
                Utilisateur utilisateur = new Utilisateur(
                        resultat.getLong("idUtilisateur"), resultat.getString("nom"),
                        resultat.getString("email"), "", "", "", Role.CLIENT);
                clients.add(new ClientCharge(utilisateur, resultat.getLong("idAdresse")));
            }
        }
        return clients;
    }

    private static List<Long> chargerProduits() throws SQLException {
        List<Long> produits = new ArrayList<>();
        String sql = "SELECT idProduit FROM Produit "
                + "WHERE nom LIKE 'Produit performance %' ORDER BY idProduit LIMIT 20000";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {
            while (resultat.next()) {
                produits.add(resultat.getLong(1));
            }
        }
        return produits;
    }

    private static long chargerOffrePourCommandes() throws SQLException {
        String sql = "SELECT o.idOffre FROM Offre o JOIN Boutique b ON b.idBoutique = o.idBoutique "
                + "WHERE b.nom = 'Boutique performance 00' ORDER BY o.idOffre LIMIT 1";
        try (Connection connexion = DBConnection.getConnection();
             PreparedStatement requete = connexion.prepareStatement(sql);
             ResultSet resultat = requete.executeQuery()) {
            if (resultat.next()) {
                return resultat.getLong(1);
            }
        }
        throw new SQLException("Aucune offre de performance n'a été trouvée.");
    }

    private static void afficherMesures(String nom, Mesures mesures) {
        List<Long> valeurs = new ArrayList<>(mesures.durees);
        Collections.sort(valeurs);
        double p95 = valeurs.isEmpty() ? 0
                : valeurs.get((int) Math.ceil(valeurs.size() * 0.95) - 1) / 1_000_000.0;
        double moyenne = valeurs.isEmpty() ? 0
                : valeurs.stream().mapToLong(Long::longValue).average().orElse(0) / 1_000_000.0;
        System.out.printf("%s : succès=%d, erreurs=%d, p95=%.2f ms, moyenne=%.2f ms\n",
                nom, mesures.succes.get(), mesures.erreurs.get(), p95, moyenne);
    }

    @FunctionalInterface
    private interface Operation {
        void executer() throws Exception;
    }

    private static class Mesures {
        private final AtomicLong succes = new AtomicLong();
        private final AtomicLong erreurs = new AtomicLong();
        private final ConcurrentLinkedQueue<Long> durees = new ConcurrentLinkedQueue<>();
    }

    private static class ClientCharge {
        private final Utilisateur utilisateur;
        private final long idAdresse;

        private ClientCharge(Utilisateur utilisateur, long idAdresse) {
            this.utilisateur = utilisateur;
            this.idAdresse = idAdresse;
        }
    }
}
