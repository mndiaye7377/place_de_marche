package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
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
import model.Boutique;
import model.Categorie;
import model.Etat;
import model.Offre;
import model.Produit;
import model.Role;
import model.StatutBoutique;
import model.Utilisateur;
import service.AuthService;
import service.BoutiqueService;
import service.CatalogueService;
import service.OffreService;
import service.PanierService;

/** Point d'entrée de l'application de place de marché. */
public final class Application {
    private static final AuthService auth = new AuthService();
    private static final BoutiqueService boutiques = new BoutiqueService();
    private static final CatalogueService catalogue = new CatalogueService();
    private static final OffreService offres = new OffreService();
    private static final PanierService panier = new PanierService();

    private Application() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // L'apparence par défaut de Swing sera utilisée.
            }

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

        JOptionPane.showMessageDialog(
                parent, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    private static String demanderTexte(Component parent, String question) {
        String reponse = JOptionPane.showInputDialog(parent, question);

        if (reponse == null) {
            return null;
        }

        return reponse.trim();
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

    /** Fenêtre de connexion et d'inscription. */
    private static class LoginFrame extends JFrame {
        LoginFrame() {
            setTitle("Place de marché - Connexion");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(420, 250);
            setLocationRelativeTo(null);

            JPanel contenu = new JPanel(new GridLayout(3, 1, 10, 10));
            contenu.setBorder(BorderFactory.createEmptyBorder(25, 35, 25, 35));

            JLabel titre = new JLabel("PLACE DE MARCHÉ", SwingConstants.CENTER);
            titre.setFont(titre.getFont().deriveFont(Font.BOLD, 20f));

            JButton boutonConnexion = new JButton("Se connecter");
            JButton boutonInscription = new JButton("Créer un compte client");

            boutonConnexion.addActionListener(e -> connecter());
            boutonInscription.addActionListener(e -> inscrire());

            contenu.add(titre);
            contenu.add(boutonConnexion);
            contenu.add(boutonInscription);
            add(contenu);
        }

        private void connecter() {
            JTextField email = new JTextField();
            JPasswordField motDePasse = new JPasswordField();

            Object[] champs = {
                    "Adresse e-mail", email,
                    "Mot de passe", motDePasse
            };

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
                    "Mot de passe (8 caractères minimum)", motDePasse
            };

            int choix = JOptionPane.showConfirmDialog(
                    this, champs, "Créer un compte client", JOptionPane.OK_CANCEL_OPTION);

            if (choix != JOptionPane.OK_OPTION) {
                return;
            }

            try {
                auth.inscrire(
                        nom.getText(),
                        email.getText(),
                        new String(motDePasse.getPassword()),
                        telephone.getText()
                );

                afficherMessage(this, "Votre compte a été créé. Vous pouvez vous connecter.");
            } catch (Exception e) {
                afficherErreur(this, e);
            }
        }
    }

    /** Fenêtre principale : les boutons dépendent du rôle de l'utilisateur. */
    private static class MainFrame extends JFrame {
        private final Utilisateur utilisateur;
        private final JTextArea zoneResultat = new JTextArea();

        MainFrame(Utilisateur utilisateur) {
            this.utilisateur = utilisateur;

            setTitle("Place de marché");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(780, 520);
            setLocationRelativeTo(null);
            setLayout(new BorderLayout(12, 12));

            ajouterEntete();
            ajouterZoneResultat();
            ajouterPiedDePage();

            actualiserAccueil();
        }

        private void ajouterEntete() {
            JPanel entete = new JPanel(new BorderLayout(8, 8));
            entete.setBorder(BorderFactory.createEmptyBorder(15, 15, 0, 15));

            JLabel bienvenue = new JLabel(
                    "Bonjour " + utilisateur.getNom() + " - " + utilisateur.getRole());
            bienvenue.setFont(bienvenue.getFont().deriveFont(Font.BOLD, 16f));

            JPanel boutons = new JPanel(new GridLayout(0, 2, 8, 8));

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

        private void ajouterZoneResultat() {
            zoneResultat.setEditable(false);
            zoneResultat.setLineWrap(true);
            zoneResultat.setWrapStyleWord(true);
            zoneResultat.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));

            JScrollPane defilement = new JScrollPane(zoneResultat);
            defilement.setBorder(BorderFactory.createTitledBorder("Résultats"));
            add(defilement, BorderLayout.CENTER);
        }

        private void ajouterPiedDePage() {
            JPanel pied = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            pied.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

            JButton deconnexion = new JButton("Déconnexion");
            deconnexion.addActionListener(e -> {
                new LoginFrame().setVisible(true);
                dispose();
            });

            pied.add(deconnexion);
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
            if (lignes.isEmpty()) {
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

        // Actions du client
        private void ajouterActionsClient(JPanel boutons) {
            ajouterBouton(boutons, "Consulter les offres",
                    () -> afficherListe(panier.offresDisponibles(utilisateur)), false);

            ajouterBouton(boutons, "Voir mon panier",
                    () -> afficherListe(panier.consulter(utilisateur)), false);

            ajouterBouton(boutons, "Ajouter au panier", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre");
                Integer quantite = demanderNombre(this, "Quantité à ajouter");

                if (idOffre != null && quantite != null) {
                    panier.ajouter(utilisateur, idOffre, quantite);
                    afficherMessage(this, "L'offre a été ajoutée au panier.");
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

            ajouterBouton(boutons, "Demander une boutique",
                    () -> demanderOuvertureBoutique(), true);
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
            afficherMessage(this, "Demande envoyée. Numéro de demande : " + id);
        }

        // Actions du vendeur
        private void ajouterActionsVendeur(JPanel boutons) {
            ajouterBouton(boutons, "Voir mes offres",
                    () -> afficherListe(offres.mesOffres(utilisateur)), false);

            ajouterBouton(boutons, "Publier une offre",
                    () -> publierOffre(), true);

            ajouterBouton(boutons, "Modifier le stock", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre");
                Integer stock = demanderNombre(this, "Nouveau stock physique");

                if (idOffre != null && stock != null) {
                    offres.ajusterStock(utilisateur, idOffre, stock);
                }
            }, true);

            ajouterBouton(boutons, "Désactiver une offre", () -> changerEtatOffre(false), true);
            ajouterBouton(boutons, "Réactiver une offre", () -> changerEtatOffre(true), true);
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

            Etat etat = (Etat) JOptionPane.showInputDialog(
                    this,
                    "État du produit",
                    "Nouvelle offre",
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    Etat.values(),
                    Etat.NEUF
            );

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

        // Actions de l'administrateur
        private void ajouterActionsAdministrateur(JPanel boutons) {
            ajouterBouton(boutons, "Boutiques en attente",
                    () -> afficherListe(boutiques.boutiquesEnAttente(utilisateur)), false);

            ajouterBouton(boutons, "Valider une boutique", () -> changerStatutBoutique(
                    StatutBoutique.VALIDEE), true);

            ajouterBouton(boutons, "Suspendre une boutique", () -> changerStatutBoutique(
                    StatutBoutique.SUSPENDUE), true);

            ajouterBouton(boutons, "Créer une catégorie",
                    () -> creerCategorie(), true);

            ajouterBouton(boutons, "Créer un produit",
                    () -> creerProduit(), true);

            ajouterBouton(boutons, "Voir les catégories",
                    () -> afficherListe(catalogue.categories(utilisateur)), false);

            ajouterBouton(boutons, "Voir les produits",
                    () -> afficherListe(catalogue.produits(utilisateur)), false);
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

            String parentTexte = demanderTexte(
                    this, "Identifiant de la catégorie parente (laisser vide si aucune)");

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

    /** Petite interface utilisée pour relier un bouton à une action. */
    private interface Action {
        void executer() throws Exception;
    }
}
