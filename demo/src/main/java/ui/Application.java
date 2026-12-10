package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.Timer;
import model.Boutique;
import model.Categorie;
import model.Etat;
import model.Offre;
import model.Produit;
import model.Role;
import model.StatutBoutique;
import model.TypeEvenement;
import model.Utilisateur;
import service.AvisService;
import service.AuthService;
import service.BoutiqueService;
import service.CatalogueService;
import service.CommandeService;
import service.ExpeditionService;
import service.OffreService;
import service.PaiementService;
import service.PanierService;
import service.RechercheService;

/** Point d'entrée de l'application de place de marché. */
public final class Application {
    private static final AuthService auth = new AuthService();
    private static final BoutiqueService boutiques = new BoutiqueService();
    private static final CatalogueService catalogue = new CatalogueService();
    private static final OffreService offres = new OffreService();
    private static final PanierService panier = new PanierService();
    private static final CommandeService commandes = new CommandeService();
    private static final RechercheService recherche = new RechercheService();
    private static final PaiementService paiements = new PaiementService();
    private static final ExpeditionService expeditions = new ExpeditionService();
    private static final AvisService avis = new AvisService();
    private static final service.TableauBordService tableaux = new service.TableauBordService();

    private Application() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // Swing utilise son apparence par défaut si le thème système n'est pas disponible.
            }

            // Les commandes non payées sont vérifiées au démarrage et chaque minute.
            try {
                commandes.expirerCommandes();
            } catch (Exception e) {
                System.err.println("Vérification des commandes : " + e.getMessage());
            }
            Timer minuterie = new Timer(60_000, e -> {
                try {
                    commandes.expirerCommandes();
                } catch (Exception erreur) {
                    System.err.println("Vérification des commandes : " + erreur.getMessage());
                }
            });
            minuterie.start();

            new LoginFrame().setVisible(true);
        });
    }

    private static void afficherMessage(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message);
    }

    private static void afficherErreur(Component parent, Exception erreur) {
        String message = erreur.getMessage();
        if (message == null || message.isBlank()) {
            message = "Une erreur est survenue.";
        }
        JOptionPane.showMessageDialog(parent, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private static String demanderTexte(Component parent, String question) {
        String reponse = JOptionPane.showInputDialog(parent, question);
        return reponse == null ? null : reponse.trim();
    }

    private static Long demanderId(Component parent, String question) {
        String reponse = demanderTexte(parent, question);
        if (reponse == null || reponse.isBlank()) {
            return null;
        }
        return Long.parseLong(reponse);
    }

    private static Integer demanderNombre(Component parent, String question) {
        String reponse = demanderTexte(parent, question);
        if (reponse == null || reponse.isBlank()) {
            return null;
        }
        return Integer.parseInt(reponse);
    }

    private static BigDecimal demanderMontant(Component parent, String question) {
        String reponse = demanderTexte(parent, question);
        if (reponse == null || reponse.isBlank()) {
            return null;
        }
        return new BigDecimal(reponse);
    }

    private static class LoginFrame extends JFrame {
        private static final long serialVersionUID = 1L;

        LoginFrame() {
            setTitle("Place de marché - Connexion");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(420, 250);
            setLocationRelativeTo(null);

            JPanel contenu = new JPanel(new GridLayout(4, 1, 10, 10));
            contenu.setBorder(BorderFactory.createEmptyBorder(25, 35, 25, 35));

            JLabel titre = new JLabel("PLACE DE MARCHÉ", SwingConstants.CENTER);
            titre.setFont(titre.getFont().deriveFont(Font.BOLD, 20f));

            JButton boutonVisiteur = new JButton("Continuer comme visiteur");
            JButton boutonConnexion = new JButton("Se connecter");
            JButton boutonInscription = new JButton("Créer un compte client");
            boutonVisiteur.addActionListener(e -> new VisiteurFrame().setVisible(true));
            boutonConnexion.addActionListener(e -> connecter());
            boutonInscription.addActionListener(e -> inscrire());

            contenu.add(titre);
            contenu.add(boutonVisiteur);
            contenu.add(boutonConnexion);
            contenu.add(boutonInscription);
            add(contenu);
        }

        private void connecter() {
            JTextField email = new JTextField();
            JPasswordField motDePasse = new JPasswordField();
            Object[] champs = {"Adresse e-mail", email, "Mot de passe", motDePasse};

            int choix = JOptionPane.showConfirmDialog(
                    this, champs, "Connexion", JOptionPane.OK_CANCEL_OPTION);
            if (choix != JOptionPane.OK_OPTION) {
                return;
            }

            try {
                Utilisateur utilisateur = auth.connecter(
                        email.getText(), new String(motDePasse.getPassword()));
                new MainFrame(utilisateur).setVisible(true);
                dispose();
            } catch (Exception e) {
                afficherErreur(this, e);
            }
        }

        private void inscrire() {
            JTextField nom = new JTextField();
            JTextField email = new JTextField();
            JTextField telephone = new JTextField();
            JPasswordField motDePasse = new JPasswordField();
            Object[] champs = {
                    "Nom complet", nom,
                    "Adresse e-mail", email,
                    "Téléphone", telephone,
                    "Mot de passe", motDePasse
            };

            int choix = JOptionPane.showConfirmDialog(
                    this, champs, "Créer un compte client", JOptionPane.OK_CANCEL_OPTION);
            if (choix != JOptionPane.OK_OPTION) {
                return;
            }

            try {
                auth.inscrire(nom.getText(), email.getText(),
                        new String(motDePasse.getPassword()), telephone.getText());
                afficherMessage(this, "Compte créé. Vous pouvez vous connecter.");
            } catch (Exception e) {
                afficherErreur(this, e);
            }
        }
    }

    /** Espace public accessible sans créer de compte. */
    private static class VisiteurFrame extends JFrame {
        private static final long serialVersionUID = 1L;
        private static final int TAILLE_PAGE = 10;
        private final JTextArea resultats = new JTextArea();
        private final JLabel pageTexte = new JLabel("Page 0 / 0", SwingConstants.CENTER);
        private int page = 0;
        private int totalOffres = 0;
        private String motCle = "";
        private Long idCategorie;
        private BigDecimal prixMinimum;
        private BigDecimal prixMaximum;
        private String etat = "";
        private String marque = "";

        VisiteurFrame() {
            setTitle("Place de marché - Visiteur");
            setSize(760, 560);
            setLocationRelativeTo(null);
            setLayout(new BorderLayout(10, 10));

            JLabel titre = new JLabel("Bienvenue sur la place de marché", SwingConstants.CENTER);
            titre.setFont(titre.getFont().deriveFont(Font.BOLD, 20f));
            titre.setBorder(BorderFactory.createEmptyBorder(15, 10, 5, 10));

            JPanel actions = new JPanel(new GridLayout(1, 4, 8, 8));
            JButton rechercher = new JButton("Rechercher");
            JButton filtrer = new JButton("Filtrer");
            JButton voirFiltres = new JButton("Valeurs des filtres");
            JButton fermer = new JButton("Fermer");
            rechercher.addActionListener(e -> rechercher());
            filtrer.addActionListener(e -> filtrer());
            voirFiltres.addActionListener(e -> {
                try { afficher(recherche.facettesVisiteur()); }
                catch (Exception erreur) { afficherErreur(this, erreur); }
            });
            fermer.addActionListener(e -> dispose());
            actions.add(rechercher);
            actions.add(filtrer);
            actions.add(voirFiltres);
            actions.add(fermer);

            resultats.setEditable(false);
            resultats.setLineWrap(true);
            resultats.setWrapStyleWord(true);
            JPanel navigation = new JPanel(new GridLayout(1, 3, 8, 8));
            JButton precedent = new JButton("Précédent");
            JButton suivant = new JButton("Suivant");
            precedent.addActionListener(e -> { if (page > 0) { page--; afficherPage(); } });
            suivant.addActionListener(e -> {
                if ((page + 1) * TAILLE_PAGE < totalOffres) { page++; afficherPage(); }
            });
            navigation.add(precedent);
            navigation.add(pageTexte);
            navigation.add(suivant);

            JPanel centre = new JPanel(new BorderLayout(8, 8));
            centre.setBorder(BorderFactory.createEmptyBorder(8, 12, 12, 12));
            centre.add(actions, BorderLayout.NORTH);
            centre.add(new JScrollPane(resultats), BorderLayout.CENTER);
            centre.add(navigation, BorderLayout.SOUTH);
            add(titre, BorderLayout.NORTH);
            add(centre, BorderLayout.CENTER);
            resultats.setText("Consultez les offres disponibles.\nPour commander, créez un compte client ou connectez-vous.");
        }

        private void afficher(List<String> lignes) {
            resultats.setText(lignes == null || lignes.isEmpty()
                    ? "Aucun résultat." : String.join("\n", lignes));
        }

        private void rechercher() {
            try {
                String mot = demanderTexte(this, "Nom du produit (facultatif)");
                motCle = mot == null ? "" : mot;
                idCategorie = null;
                prixMinimum = null;
                prixMaximum = null;
                etat = "";
                marque = "";
                page = 0;
                afficherPage();
            } catch (Exception erreur) { afficherErreur(this, erreur); }
        }

        private void filtrer() {
            try {
                String categorie = demanderTexte(this, "Identifiant de catégorie (facultatif)");
                String minimum = demanderTexte(this, "Prix minimum (facultatif)");
                String maximum = demanderTexte(this, "Prix maximum (facultatif)");
                String etat = demanderTexte(this, "État : NEUF ou OCCASION (facultatif)");
                String marque = demanderTexte(this, "Marque (facultatif)");
                motCle = "";
                idCategorie = categorie == null || categorie.isBlank() ? null : Long.valueOf(categorie);
                prixMinimum = minimum == null || minimum.isBlank() ? null : new BigDecimal(minimum);
                prixMaximum = maximum == null || maximum.isBlank() ? null : new BigDecimal(maximum);
                this.etat = etat == null ? "" : etat;
                this.marque = marque == null ? "" : marque;
                page = 0;
                afficherPage();
            } catch (Exception erreur) { afficherErreur(this, erreur); }
        }

        private void afficherPage() {
            try {
                List<String> lignes = recherche.rechercherVisiteur(
                        motCle, idCategorie, prixMinimum, prixMaximum,
                        etat, marque, page, TAILLE_PAGE);
                totalOffres = recherche.compterOffresVisiteur(
                        motCle, idCategorie, prixMinimum, prixMaximum, etat, marque);
                resultats.setText(lignes.isEmpty() ? "Aucune offre trouvée."
                        : String.join("\n", lignes));
                int totalPages = Math.max(1, (totalOffres + TAILLE_PAGE - 1) / TAILLE_PAGE);
                pageTexte.setText("Page " + (page + 1) + " / " + totalPages
                        + " - " + totalOffres + " offre(s)");
            } catch (Exception erreur) {
                afficherErreur(this, erreur);
            }
        }
    }

    /** Les actions sont affichées selon le type de compte. */
    private static class MainFrame extends JFrame {
        private static final long serialVersionUID = 1L;
        private final transient Utilisateur utilisateur;
        private final JTextArea zoneResultat = new JTextArea();

        MainFrame(Utilisateur utilisateur) {
            this.utilisateur = utilisateur;
            setTitle("Place de marché");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(980, 720);
            setLocationRelativeTo(null);
            setLayout(new BorderLayout(10, 10));

            ajouterEntete();
            ajouterResultats();
            ajouterDeconnexion();
            actualiserAccueil();
        }

        private void ajouterEntete() {
            JPanel entete = new JPanel(new BorderLayout(8, 8));
            entete.setBorder(BorderFactory.createEmptyBorder(12, 12, 0, 12));

            JLabel bienvenue = new JLabel("Bonjour " + utilisateur.getNom()
                    + " - " + utilisateur.getRole());
            bienvenue.setFont(bienvenue.getFont().deriveFont(Font.BOLD, 16f));

            JPanel boutons = new JPanel(new GridLayout(0, 3, 7, 7));
            ajouterBouton(boutons, "Tableau de bord", () -> afficherTableauDeBord(), false);
            if (utilisateur.getRole() == Role.CLIENT) {
                ajouterActionsClient(boutons);
            } else if (utilisateur.getRole() == Role.VENDEUR) {
                ajouterActionsVendeur(boutons);
            } else if (utilisateur.getRole() == Role.ADMIN) {
                ajouterActionsAdministrateur(boutons);
            }

            entete.add(bienvenue, BorderLayout.NORTH);
            entete.add(boutons, BorderLayout.CENTER);
            add(entete, BorderLayout.NORTH);
        }

        private void ajouterResultats() {
            zoneResultat.setEditable(false);
            zoneResultat.setLineWrap(true);
            zoneResultat.setWrapStyleWord(true);
            zoneResultat.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            JScrollPane defilement = new JScrollPane(zoneResultat);
            defilement.setBorder(BorderFactory.createTitledBorder("Résultats"));
            add(defilement, BorderLayout.CENTER);
        }

        private void ajouterDeconnexion() {
            JPanel pied = new JPanel(new BorderLayout());
            pied.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
            JButton bouton = new JButton("Déconnexion");
            bouton.addActionListener(e -> {
                new LoginFrame().setVisible(true);
                dispose();
            });
            pied.add(bouton, BorderLayout.EAST);
            add(pied, BorderLayout.SOUTH);
        }

        private void ajouterBouton(JPanel panneau, String texte,
                Action action, boolean actualiser) {
            JButton bouton = new JButton(texte);
            bouton.addActionListener(e -> {
                try {
                    action.executer();
                    if (actualiser) {
                        actualiserAccueil();
                    }
                } catch (Exception erreur) {
                    afficherErreur(this, erreur);
                }
            });
            panneau.add(bouton);
        }

        private void afficherListe(List<String> lignes) {
            if (lignes == null || lignes.isEmpty()) {
                zoneResultat.setText("Aucun résultat à afficher.");
            } else {
                zoneResultat.setText(String.join("\n", lignes));
            }
        }

        private void actualiserAccueil() {
            try {
                if (utilisateur.getRole() == Role.CLIENT) {
                    afficherListe(panier.consulter(utilisateur));
                } else if (utilisateur.getRole() == Role.VENDEUR) {
                    afficherListe(offres.mesOffres(utilisateur));
                } else {
                    afficherListe(boutiques.boutiquesEnAttente(utilisateur));
                }
            } catch (Exception e) {
                afficherErreur(this, e);
            }
        }

        /** Affiche les indicateurs utiles à l'activité du compte. */
        private void afficherTableauDeBord() throws Exception {
            if (utilisateur.getRole() == Role.VENDEUR) {
                afficherListe(tableaux.vendeur(utilisateur));
            } else if (utilisateur.getRole() == Role.ADMIN) {
                afficherListe(tableaux.administrateur(utilisateur));
            } else {
                List<String> articles = panier.consulter(utilisateur);
                List<String> liste = commandes.mesCommandes(utilisateur);
                StringBuilder texte = new StringBuilder("TABLEAU DE BORD CLIENT\n\n");
                texte.append("Articles dans le panier : ").append(articles.size()).append("\n");
                texte.append("Commandes : ").append(liste.size()).append("\n\n");
                texte.append(String.join("\n", liste));
                zoneResultat.setText(texte.toString());
            }
        }

        /** Prépare un aperçu puis imprime le document commercial adapté au rôle. */
        private void imprimerDocument() throws Exception {
            String type;
            List<String> details;
            if (utilisateur.getRole() == Role.CLIENT) {
                afficherListe(commandes.mesCommandes(utilisateur));
                Long id = demanderId(this, "Numéro de la commande à facturer");
                if (id == null) return;
                type = "FACTURE CLIENT";
                details = commandes.detailsCommande(utilisateur, id);
            } else {
                String[] choix = {"bon de préparation", "étiquette d'expédition", "relevé vendeur"};
                type = (String) JOptionPane.showInputDialog(this,
                        "Choisissez le document", "Impression", JOptionPane.QUESTION_MESSAGE,
                        null, choix, choix[0]);
                if (type == null) return;
                if ("relevé vendeur".equals(type)) {
                    String debutTexte = demanderTexte(this, "Date de début (AAAA-MM-JJ)");
                    String finTexte = demanderTexte(this, "Date de fin (AAAA-MM-JJ)");
                    if (debutTexte == null || finTexte == null) return;
                    details = tableaux.releve(utilisateur,
                            java.time.LocalDate.parse(debutTexte),
                            java.time.LocalDate.parse(finTexte));
                    type = "RELEVÉ VENDEUR";
                } else {
                    afficherListe(commandes.commandesDeMaBoutique(utilisateur));
                    Long id = demanderId(this, "Numéro de la sous-commande");
                    if (id == null) return;
                    if ("bon de préparation".equals(type)) {
                        details = commandes.detailsSousCommande(utilisateur, id);
                        type = "BON DE PRÉPARATION";
                    } else {
                        details = tableaux.etiquette(utilisateur, id);
                        type = "ÉTIQUETTE D'EXPÉDITION";
                    }
                }
            }

            StringBuilder contenu = new StringBuilder("PLACE DE MARCHÉ MULTI-VENDEURS\n");
            contenu.append(type).append("\nDate : ").append(java.time.LocalDate.now())
                    .append("\nÉmis pour : ").append(utilisateur.getNom()).append("\n\n");
            for (String ligne : details) contenu.append(ligne).append("\n");
            contenu.append("\nDocument généré par l'application de démonstration.");
            JTextArea apercu = new JTextArea(contenu.toString(), 24, 62);
            apercu.setEditable(false);
            apercu.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            int confirmer = JOptionPane.showConfirmDialog(this, new JScrollPane(apercu),
                    "Aperçu avant impression", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (confirmer != JOptionPane.OK_OPTION) return;
            try {
                apercu.print();
            } catch (PrinterException erreur) {
                throw new IllegalStateException("Erreur d'impression : " + erreur.getMessage(), erreur);
            }
        }

        // Actions du client
        private void ajouterActionsClient(JPanel boutons) {
            ajouterBouton(boutons, "Rechercher des offres", () -> rechercherOffres(), false);
            ajouterBouton(boutons, "Voir les filtres", () ->
                    afficherListe(recherche.facettes(utilisateur)), false);
            ajouterBouton(boutons, "Consulter les offres", () ->
                    afficherListe(panier.offresDisponibles(utilisateur)), false);
            ajouterBouton(boutons, "Voir mon panier", () ->
                    afficherListe(panier.consulter(utilisateur)), false);

            ajouterBouton(boutons, "Ajouter au panier", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre");
                Integer quantite = demanderNombre(this, "Quantité à ajouter");
                if (idOffre != null && quantite != null) {
                    panier.ajouter(utilisateur, idOffre, quantite);
                    afficherMessage(this, "Article ajouté au panier.");
                }
            }, true);

            ajouterBouton(boutons, "Modifier une quantité", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre");
                Integer quantite = demanderNombre(this, "Nouvelle quantité (0 pour retirer)");
                if (idOffre != null && quantite != null) {
                    panier.modifier(utilisateur, idOffre, quantite);
                }
            }, true);

            ajouterBouton(boutons, "Retirer une offre", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre");
                if (idOffre != null) {
                    panier.retirer(utilisateur, idOffre);
                }
            }, true);

            ajouterBouton(boutons, "Ajouter une adresse", () -> ajouterAdresse(), true);
            ajouterBouton(boutons, "Créer une commande", () -> creerCommande(), false);
            ajouterBouton(boutons, "Mes commandes", () ->
                    afficherListe(commandes.mesCommandes(utilisateur)), false);
            ajouterBouton(boutons, "Annuler une commande", () -> annulerCommande(), true);
            ajouterBouton(boutons, "Payer une commande", () -> payerCommande(), false);
            ajouterBouton(boutons, "Rembourser une commande", () -> rembourserCommande(), false);
            ajouterBouton(boutons, "Suivre une commande", () -> suivreCommande(), false);
            ajouterBouton(boutons, "Laisser un avis", () -> deposerAvis(), true);
            ajouterBouton(boutons, "Voir les avis", () -> voirAvis(), false);
            ajouterBouton(boutons, "Imprimer un document", () -> imprimerDocument(), false);
            ajouterBouton(boutons, "Demander une boutique", () ->
                    demanderOuvertureBoutique(), true);
        }

        private void rechercherOffres() throws Exception {
            String motCle = demanderTexte(this, "Mot à rechercher (facultatif)");
            String categorieTexte = demanderTexte(this, "Identifiant de catégorie (facultatif)");
            String minimumTexte = demanderTexte(this, "Prix minimum (facultatif)");
            String maximumTexte = demanderTexte(this, "Prix maximum (facultatif)");
            String etat = demanderTexte(this, "État : NEUF ou OCCASION (facultatif)");
            String marque = demanderTexte(this, "Marque (facultatif)");

            Long idCategorie = categorieTexte == null || categorieTexte.isBlank()
                    ? null : Long.parseLong(categorieTexte);
            BigDecimal minimum = minimumTexte == null || minimumTexte.isBlank()
                    ? null : new BigDecimal(minimumTexte);
            BigDecimal maximum = maximumTexte == null || maximumTexte.isBlank()
                    ? null : new BigDecimal(maximumTexte);

            afficherListe(recherche.rechercher(utilisateur, motCle, idCategorie,
                    minimum, maximum, etat, marque));
        }

        private void ajouterAdresse() throws Exception {
            String rue = demanderTexte(this, "Rue et numéro de maison");
            String ville = demanderTexte(this, "Ville");
            if (rue == null || ville == null) {
                return;
            }
            long idAdresse = commandes.ajouterAdresse(utilisateur, rue, ville);
            afficherMessage(this, "Adresse enregistrée. Numéro : " + idAdresse);
            afficherListe(commandes.mesAdresses(utilisateur));
        }

        private void creerCommande() throws Exception {
            afficherListe(commandes.mesAdresses(utilisateur));
            Long idAdresse = demanderId(this, "Identifiant de l'adresse de livraison affichée");
            if (idAdresse == null) {
                return;
            }
            long idCommande = commandes.creerCommande(utilisateur, idAdresse);
            afficherMessage(this, "Commande n° " + idCommande
                    + " créée. Vous avez 15 minutes pour effectuer le paiement.");
            afficherListe(commandes.mesCommandes(utilisateur));
        }

        private void annulerCommande() throws Exception {
            afficherListe(commandes.mesCommandes(utilisateur));
            Long idCommande = demanderId(this, "Numéro de la commande à annuler");
            if (idCommande != null) {
                commandes.annuler(utilisateur, idCommande);
                afficherMessage(this, "Commande annulée. Le stock réservé a été libéré.");
            }
        }

        private void payerCommande() throws Exception {
            afficherListe(commandes.mesCommandes(utilisateur));
            Long idCommande = demanderId(this, "Numéro de la commande à payer");
            if (idCommande == null) {
                return;
            }

            Object[] choix = {"Paiement accepté", "Paiement refusé", "Retour"};
            int resultat = JOptionPane.showOptionDialog(this,
                    "Choisissez le résultat du paiement simulé.", "Paiement de test",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, choix, choix[0]);
            if (resultat == 0) {
                paiements.payer(utilisateur, idCommande, true);
                afficherMessage(this, "Paiement simulé accepté. Le stock a été débité.");
                afficherListe(commandes.mesCommandes(utilisateur));
            } else if (resultat == 1) {
                paiements.payer(utilisateur, idCommande, false);
                afficherMessage(this, "Paiement refusé. La commande reste en attente jusqu'à expiration.");
                afficherListe(commandes.mesCommandes(utilisateur));
            }
        }

        private void rembourserCommande() throws Exception {
            afficherListe(commandes.mesCommandes(utilisateur));
            Long idCommande = demanderId(this, "Numéro de la commande à rembourser");
            if (idCommande == null) {
                return;
            }
            int choix = JOptionPane.showConfirmDialog(this,
                    "Le remboursement complet est simulé et possible avant l'expédition. Continuer ?",
                    "Confirmer le remboursement", JOptionPane.YES_NO_OPTION);
            if (choix == JOptionPane.YES_OPTION) {
                long id = paiements.rembourser(utilisateur, idCommande);
                afficherMessage(this, "Remboursement enregistré. Référence : " + id);
                afficherListe(commandes.mesCommandes(utilisateur));
            }
        }

        private void suivreCommande() throws Exception {
            Long idCommande = demanderId(this, "Numéro de la commande à suivre");
            if (idCommande != null) {
                afficherListe(expeditions.suiviClient(utilisateur, idCommande));
            }
        }

        private void deposerAvis() throws Exception {
            afficherListe(avis.mesArticlesACommenter(utilisateur));
            Long idLigne = demanderId(this, "Numéro de la ligne livrée à noter");
            Integer note = demanderNombre(this, "Note de 1 à 5");
            if (idLigne == null || note == null) {
                return;
            }
            String commentaire = demanderTexte(this, "Commentaire (facultatif)");
            long idAvis = avis.deposer(utilisateur, idLigne, note,
                    commentaire == null ? "" : commentaire);
            afficherMessage(this, "Avis enregistré. Numéro : " + idAvis);
        }

        private void voirAvis() throws Exception {
            Long idProduit = demanderId(this, "Identifiant du produit");
            if (idProduit != null) {
                afficherListe(avis.voirAvis(utilisateur, idProduit));
            }
        }

        private void demanderOuvertureBoutique() throws Exception {
            JTextField nom = new JTextField();
            JTextField description = new JTextField();
            JTextField coordonnees = new JTextField();
            Object[] champs = {
                    "Nom de la boutique", nom,
                    "Description", description,
                    "Coordonnées de reversement", coordonnees
            };
            int choix = JOptionPane.showConfirmDialog(
                    this, champs, "Demander une boutique", JOptionPane.OK_CANCEL_OPTION);
            if (choix != JOptionPane.OK_OPTION) {
                return;
            }

            Boutique boutique = new Boutique();
            boutique.setNom(nom.getText());
            boutique.setDescription(description.getText());
            boutique.setCoordonneesReversement(coordonnees.getText());
            long id = boutiques.demanderOuverture(utilisateur, boutique);
            afficherMessage(this, "Demande envoyée. Numéro : " + id);
        }

        // Actions du vendeur
        private void ajouterActionsVendeur(JPanel boutons) {
            ajouterBouton(boutons, "Voir mes offres", () ->
                    afficherListe(offres.mesOffres(utilisateur)), false);
            ajouterBouton(boutons, "Publier une offre", () -> publierOffre(), true);
            ajouterBouton(boutons, "Modifier le stock", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre");
                Integer stock = demanderNombre(this, "Nouveau stock physique");
                if (idOffre != null && stock != null) {
                    offres.ajusterStock(utilisateur, idOffre, stock);
                }
            }, true);
            ajouterBouton(boutons, "Désactiver une offre", () -> changerEtatOffre(false), true);
            ajouterBouton(boutons, "Réactiver une offre", () -> changerEtatOffre(true), true);
            ajouterBouton(boutons, "Mes commandes", () ->
                    afficherListe(commandes.commandesDeMaBoutique(utilisateur)), false);
            ajouterBouton(boutons, "Créer une expédition", () -> creerExpedition(), false);
            ajouterBouton(boutons, "Mettre à jour le suivi", () -> mettreAJourSuivi(), false);
            ajouterBouton(boutons, "Imprimer un document", () -> imprimerDocument(), false);
        }

        private void publierOffre() throws Exception {
            long idBoutique = offres.maBoutique(utilisateur);
            if (idBoutique < 1) {
                throw new IllegalStateException("Aucune boutique n'est associée à ce compte.");
            }

            Long idProduit = demanderId(this, "Identifiant du produit");
            String prixTexte = demanderTexte(this, "Prix en FCFA");
            Integer stock = demanderNombre(this, "Stock physique");
            Integer seuil = demanderNombre(this, "Seuil d'alerte du stock");
            if (idProduit == null || prixTexte == null || stock == null || seuil == null) {
                return;
            }

            Etat etat = (Etat) JOptionPane.showInputDialog(this, "État du produit",
                    "Nouvelle offre", JOptionPane.QUESTION_MESSAGE, null,
                    Etat.values(), Etat.NEUF);
            if (etat == null) {
                return;
            }

            Offre offre = new Offre();
            offre.setIdBoutique(idBoutique);
            offre.setIdProduit(idProduit);
            offre.setPrix(new BigDecimal(prixTexte));
            offre.setStockPhysique(stock);
            offre.setSeuilAlerte(seuil);
            offre.setEtat(etat);
            long idOffre = offres.publier(utilisateur, offre);
            afficherMessage(this, "Offre créée. Numéro : " + idOffre);
        }

        private void changerEtatOffre(boolean active) throws Exception {
            Long idOffre = demanderId(this, "Identifiant de l'offre");
            if (idOffre != null) {
                offres.activer(utilisateur, idOffre, active);
            }
        }

        private void creerExpedition() throws Exception {
            afficherListe(commandes.commandesDeMaBoutique(utilisateur));
            Long idSousCommande = demanderId(this, "Numéro de la sous-commande payée");
            if (idSousCommande == null) {
                return;
            }
            String transporteur = demanderTexte(this, "Nom du transporteur");
            String numeroSuivi = demanderTexte(this, "Numéro de suivi");
            if (transporteur == null || numeroSuivi == null) {
                return;
            }
            long id = expeditions.creerExpedition(utilisateur, idSousCommande,
                    transporteur, numeroSuivi);
            afficherMessage(this, "Expédition créée. Référence : " + id);
            afficherListe(commandes.commandesDeMaBoutique(utilisateur));
        }

        private void mettreAJourSuivi() throws Exception {
            afficherListe(commandes.commandesDeMaBoutique(utilisateur));
            Long idSousCommande = demanderId(this, "Numéro de la sous-commande");
            if (idSousCommande == null) {
                return;
            }
            TypeEvenement[] choix = {
                    TypeEvenement.EXPEDIEE,
                    TypeEvenement.EN_TRANSIT,
                    TypeEvenement.LIVREE
            };
            TypeEvenement nouvelEtat = (TypeEvenement) JOptionPane.showInputDialog(
                    this, "Nouvel état du colis", "Suivi du colis",
                    JOptionPane.QUESTION_MESSAGE, null, choix, choix[0]);
            if (nouvelEtat != null) {
                expeditions.mettreAJourSuivi(utilisateur, idSousCommande, nouvelEtat);
                afficherListe(commandes.commandesDeMaBoutique(utilisateur));
            }
        }

        // Actions de l'administrateur
        private void ajouterActionsAdministrateur(JPanel boutons) {
            ajouterBouton(boutons, "Boutiques en attente", () ->
                    afficherListe(boutiques.boutiquesEnAttente(utilisateur)), false);
            ajouterBouton(boutons, "Valider une boutique", () ->
                    changerStatutBoutique(StatutBoutique.VALIDEE), true);
            ajouterBouton(boutons, "Suspendre une boutique", () ->
                    changerStatutBoutique(StatutBoutique.SUSPENDUE), true);
            ajouterBouton(boutons, "Créer une catégorie", () -> creerCategorie(), true);
            ajouterBouton(boutons, "Créer un produit", () -> creerProduit(), true);
            ajouterBouton(boutons, "Voir les catégories", () ->
                    afficherListe(catalogue.categories(utilisateur)), false);
            ajouterBouton(boutons, "Voir les produits", () ->
                    afficherListe(catalogue.produits(utilisateur)), false);
        }

        private void changerStatutBoutique(StatutBoutique statut) throws Exception {
            Long idBoutique = demanderId(this, "Identifiant de la boutique");
            if (idBoutique != null) {
                boutiques.validerOuSuspendre(utilisateur, idBoutique, statut);
            }
        }

        private void creerCategorie() throws Exception {
            String nom = demanderTexte(this, "Nom de la catégorie");
            if (nom == null || nom.isBlank()) {
                return;
            }
            String parentTexte = demanderTexte(this,
                    "Identifiant de la catégorie parente (vide si aucune)");
            Categorie categorie = new Categorie();
            categorie.setNom(nom);
            if (parentTexte != null && !parentTexte.isBlank()) {
                Categorie parent = new Categorie();
                parent.setId(Long.parseLong(parentTexte));
                categorie.setParent(parent);
            }
            long id = catalogue.creerCategorie(utilisateur, categorie);
            afficherMessage(this, "Catégorie créée. Numéro : " + id);
        }

        private void creerProduit() throws Exception {
            JTextField nom = new JTextField();
            JTextField description = new JTextField();
            JTextField marque = new JTextField();
            JTextField idCategorie = new JTextField();
            Object[] champs = {
                    "Nom du produit", nom,
                    "Description", description,
                    "Marque", marque,
                    "Identifiant de la catégorie", idCategorie
            };
            int choix = JOptionPane.showConfirmDialog(
                    this, champs, "Créer un produit", JOptionPane.OK_CANCEL_OPTION);
            if (choix != JOptionPane.OK_OPTION) {
                return;
            }
            Produit produit = new Produit();
            produit.setNom(nom.getText());
            produit.setDescription(description.getText());
            produit.setMarque(marque.getText());
            produit.setIdCategorie(Long.parseLong(idCategorie.getText().trim()));
            long id = catalogue.creerProduit(utilisateur, produit);
            afficherMessage(this, "Produit créé. Numéro : " + id);
        }
    }

    private interface Action {
        void executer() throws Exception;
    }
}
