package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Cursor;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JSeparator;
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
    // Charte graphique : bleu nuit, ivoire et vert émeraude.
    private static final Color NAVY = new Color(15, 31, 56);
    private static final Color EMERALD = new Color(35, 184, 151);
    private static final Color EMERALD_DARK = new Color(18, 133, 111);
    private static final Color SURFACE = new Color(255, 255, 255);
    private static final Color BACKGROUND = new Color(246, 248, 247);
    private static final Color TEXT = new Color(25, 42, 67);
    private static final Color MUTED = new Color(105, 119, 137);
    private static final Color BORDER = new Color(222, 230, 227);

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
            configurerThemeSwing();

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

    private static void configurerThemeSwing() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Button.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Label.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("TextField.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("TextArea.font", new Font("Segoe UI", Font.PLAIN, 13));
    }

    private static void styliserBouton(JButton bouton, Color fond, Color texte) {
        bouton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        bouton.setBackground(fond);
        bouton.setForeground(texte);
        bouton.setFocusPainted(false);
        bouton.setOpaque(true);
        bouton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(fond.equals(SURFACE) ? BORDER : fond),
                BorderFactory.createEmptyBorder(10, 15, 10, 15)));
        bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private static JLabel titreSection(String texte) {
        JLabel label = new JLabel(texte);
        label.setFont(new Font("Segoe UI", Font.BOLD, 10));
        label.setForeground(new Color(162, 181, 199));
        label.setBorder(BorderFactory.createEmptyBorder(14, 10, 5, 4));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static String roleLibelle(Role role) {
        return switch (role) {
            case CLIENT -> "Espace client";
            case VENDEUR -> "Espace vendeur";
            case ADMIN -> "Administration";
        };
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
            setTitle("Place de marché multi-vendeurs — Accueil");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(900, 560);
            setMinimumSize(new Dimension(780, 500));
            setLocationRelativeTo(null);

            JPanel racine = new JPanel(new BorderLayout());
            racine.setBackground(BACKGROUND);

            JPanel marque = new JPanel();
            marque.setLayout(new BoxLayout(marque, BoxLayout.Y_AXIS));
            marque.setBackground(NAVY);
            marque.setPreferredSize(new Dimension(315, 0));
            marque.setBorder(BorderFactory.createEmptyBorder(48, 34, 38, 30));
            JLabel symbole = new JLabel("◇");
            symbole.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 58));
            symbole.setForeground(EMERALD);
            JLabel nom = new JLabel("PLACE DE MARCHÉ");
            nom.setFont(new Font("Segoe UI", Font.BOLD, 23));
            nom.setForeground(Color.WHITE);
            JLabel sousNom = new JLabel("MULTI-VENDEURS");
            sousNom.setFont(new Font("Segoe UI", Font.BOLD, 11));
            sousNom.setForeground(new Color(132, 220, 203));
            sousNom.setBorder(BorderFactory.createEmptyBorder(3, 0, 26, 0));
            JLabel promesse = new JLabel("<html><div style='width:220px'>Le catalogue de plusieurs boutiques, un seul espace pour découvrir, commander et suivre vos achats.</div></html>");
            promesse.setFont(new Font("Segoe UI", Font.PLAIN, 15));
            promesse.setForeground(new Color(220, 228, 239));
            promesse.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
            JLabel note = new JLabel("ACHETER  ·  VENDRE  ·  GRANDIR");
            note.setFont(new Font("Segoe UI", Font.BOLD, 10));
            note.setForeground(new Color(150, 168, 190));
            marque.add(symbole);
            marque.add(Box.createVerticalStrut(12));
            marque.add(nom);
            marque.add(sousNom);
            marque.add(promesse);
            marque.add(Box.createVerticalGlue());
            marque.add(new JSeparator());
            marque.add(Box.createVerticalStrut(14));
            marque.add(note);

            JPanel droite = new JPanel(new BorderLayout());
            droite.setBackground(BACKGROUND);
            droite.setBorder(BorderFactory.createEmptyBorder(58, 58, 48, 58));
            JLabel surtitre = new JLabel("BIENVENUE SUR VOTRE PLACE DE MARCHÉ");
            surtitre.setFont(new Font("Segoe UI", Font.BOLD, 10));
            surtitre.setForeground(EMERALD_DARK);
            JLabel titre = new JLabel("Comment souhaitez-vous continuer ?");
            titre.setFont(new Font("Segoe UI", Font.BOLD, 25));
            titre.setForeground(NAVY);
            JLabel description = new JLabel("Choisissez votre espace pour commencer.");
            description.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            description.setForeground(MUTED);

            JPanel intro = new JPanel();
            intro.setOpaque(false);
            intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));
            intro.add(surtitre);
            intro.add(Box.createVerticalStrut(13));
            intro.add(titre);
            intro.add(Box.createVerticalStrut(8));
            intro.add(description);

            JPanel choix = new JPanel(new GridLayout(3, 1, 0, 12));
            choix.setOpaque(false);
            choix.setBorder(BorderFactory.createEmptyBorder(36, 0, 0, 0));
            JButton boutonVisiteur = new JButton("Explorer le catalogue  →");
            JButton boutonConnexion = new JButton("Se connecter");
            JButton boutonInscription = new JButton("Créer un compte client");
            styliserBouton(boutonVisiteur, EMERALD, NAVY);
            styliserBouton(boutonConnexion, NAVY, Color.WHITE);
            styliserBouton(boutonInscription, SURFACE, TEXT);
            boutonVisiteur.setPreferredSize(new Dimension(390, 52));
            boutonConnexion.setPreferredSize(new Dimension(390, 52));
            boutonInscription.setPreferredSize(new Dimension(390, 52));
            boutonVisiteur.addActionListener(e -> new VisiteurFrame().setVisible(true));
            boutonConnexion.addActionListener(e -> connecter());
            boutonInscription.addActionListener(e -> inscrire());
            choix.add(boutonVisiteur);
            choix.add(boutonConnexion);
            choix.add(boutonInscription);

            JLabel bas = new JLabel("Application de place de marché multi-vendeurs");
            bas.setForeground(MUTED);
            bas.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            bas.setBorder(BorderFactory.createEmptyBorder(24, 0, 0, 0));
            droite.add(intro, BorderLayout.NORTH);
            droite.add(choix, BorderLayout.CENTER);
            droite.add(bas, BorderLayout.SOUTH);

            racine.add(marque, BorderLayout.WEST);
            racine.add(droite, BorderLayout.CENTER);
            setContentPane(racine);
        }

        private void connecter() {
            JTextField email = new JTextField(22);
            JPasswordField motDePasse = new JPasswordField(22);
            Object[] champs = {"Adresse e-mail", email, "Mot de passe", motDePasse};

            int choix = JOptionPane.showConfirmDialog(
                    this, champs, "Connexion à votre espace", JOptionPane.OK_CANCEL_OPTION);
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
            JTextField nom = new JTextField(22);
            JTextField email = new JTextField(22);
            JTextField telephone = new JTextField(22);
            JPasswordField motDePasse = new JPasswordField(22);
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
                afficherMessage(this, "Compte client créé. Vous pouvez vous connecter.");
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
        private final JLabel pageTexte = new JLabel("Prêt à rechercher", SwingConstants.CENTER);
        private int page = 0;
        private int totalOffres = 0;
        private String motCle = "";
        private Long idCategorie;
        private BigDecimal prixMinimum;
        private BigDecimal prixMaximum;
        private String etat = "";
        private String marque = "";

        VisiteurFrame() {
            setTitle("Catalogue — Place de marché multi-vendeurs");
            setSize(1080, 720);
            setMinimumSize(new Dimension(850, 600));
            setLocationRelativeTo(null);
            getContentPane().setBackground(BACKGROUND);
            setLayout(new BorderLayout(0, 0));

            JPanel entete = new JPanel(new BorderLayout(8, 8));
            entete.setBackground(SURFACE);
            entete.setBorder(BorderFactory.createEmptyBorder(23, 30, 20, 30));
            JPanel titres = new JPanel();
            titres.setOpaque(false);
            titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
            JLabel fil = new JLabel("ESPACE PUBLIC  /  CATALOGUE");
            fil.setFont(new Font("Segoe UI", Font.BOLD, 10));
            fil.setForeground(EMERALD_DARK);
            JLabel titre = new JLabel("Découvrez les offres des boutiques");
            titre.setFont(new Font("Segoe UI", Font.BOLD, 27));
            titre.setForeground(NAVY);
            JLabel sousTitre = new JLabel("Recherchez un produit, comparez les offres et trouvez ce qu'il vous faut.");
            sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            sousTitre.setForeground(MUTED);
            titres.add(fil);
            titres.add(Box.createVerticalStrut(8));
            titres.add(titre);
            titres.add(Box.createVerticalStrut(5));
            titres.add(sousTitre);
            entete.add(titres, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 12));
            actions.setBackground(BACKGROUND);
            actions.setBorder(BorderFactory.createEmptyBorder(8, 22, 4, 22));
            JButton rechercher = new JButton("Rechercher");
            JButton filtrer = new JButton("Filtrer le catalogue");
            JButton voirFiltres = new JButton("Valeurs des filtres");
            JButton fermer = new JButton("Fermer");
            styliserBouton(rechercher, EMERALD, NAVY);
            styliserBouton(filtrer, SURFACE, TEXT);
            styliserBouton(voirFiltres, SURFACE, TEXT);
            styliserBouton(fermer, NAVY, Color.WHITE);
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
            resultats.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            resultats.setForeground(TEXT);
            resultats.setBackground(SURFACE);
            resultats.setMargin(new java.awt.Insets(20, 22, 20, 22));
            JScrollPane defilement = new JScrollPane(resultats);
            defilement.setBorder(BorderFactory.createLineBorder(BORDER));
            defilement.getViewport().setBackground(SURFACE);

            JPanel navigation = new JPanel(new BorderLayout());
            navigation.setOpaque(false);
            navigation.setBorder(BorderFactory.createEmptyBorder(13, 4, 0, 4));
            JButton precedent = new JButton("← Précédent");
            JButton suivant = new JButton("Suivant →");
            styliserBouton(precedent, SURFACE, TEXT);
            styliserBouton(suivant, SURFACE, TEXT);
            pageTexte.setFont(new Font("Segoe UI", Font.BOLD, 12));
            pageTexte.setForeground(MUTED);
            precedent.addActionListener(e -> { if (page > 0) { page--; afficherPage(); } });
            suivant.addActionListener(e -> {
                if ((page + 1) * TAILLE_PAGE < totalOffres) { page++; afficherPage(); }
            });
            navigation.add(precedent, BorderLayout.WEST);
            navigation.add(pageTexte, BorderLayout.CENTER);
            navigation.add(suivant, BorderLayout.EAST);

            JPanel contenu = new JPanel(new BorderLayout(0, 10));
            contenu.setBackground(BACKGROUND);
            contenu.setBorder(BorderFactory.createEmptyBorder(18, 24, 24, 24));
            contenu.add(actions, BorderLayout.NORTH);
            contenu.add(defilement, BorderLayout.CENTER);
            contenu.add(navigation, BorderLayout.SOUTH);
            add(entete, BorderLayout.NORTH);
            add(contenu, BorderLayout.CENTER);
            resultats.setText("Consultez les offres publiées par les boutiques.\n\nPour ajouter une offre à votre panier et passer commande, créez un compte client ou connectez-vous.");
        }

        private void afficher(List<String> lignes) {
            resultats.setText(lignes == null || lignes.isEmpty()
                    ? "Aucun résultat." : String.join("\n", lignes));
            resultats.setCaretPosition(0);
        }

        private void rechercher() {
            try {
                String mot = demanderTexte(this, "Nom du produit ou mot-clé (facultatif)");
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
                String minimum = demanderTexte(this, "Prix minimum en FCFA (facultatif)");
                String maximum = demanderTexte(this, "Prix maximum en FCFA (facultatif)");
                String etat = demanderTexte(this, "État de l'offre : NEUF ou OCCASION (facultatif)");
                String marque = demanderTexte(this, "Marque du produit (facultatif)");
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
                afficher(lignes.isEmpty() ? List.of("Aucune offre ne correspond à votre recherche.") : lignes);
                int totalPages = Math.max(1, (totalOffres + TAILLE_PAGE - 1) / TAILLE_PAGE);
                pageTexte.setText("Page " + (page + 1) + " / " + totalPages
                        + "   ·   " + totalOffres + " offre(s)");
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
            setTitle("Place de marché multi-vendeurs — " + roleLibelle(utilisateur.getRole()));
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1260, 820);
            setMinimumSize(new Dimension(1000, 680));
            setLocationRelativeTo(null);
            getContentPane().setBackground(BACKGROUND);
            setLayout(new BorderLayout());

            ajouterEntete();
            ajouterResultats();
            ajouterDeconnexion();
            actualiserAccueil();
        }

        /** Navigation latérale permanente, adaptée au rôle connecté. */
        private void ajouterEntete() {
            JPanel sidebar = new JPanel(new BorderLayout());
            sidebar.setBackground(NAVY);
            sidebar.setPreferredSize(new Dimension(252, 0));

            JPanel marque = new JPanel();
            marque.setLayout(new BoxLayout(marque, BoxLayout.Y_AXIS));
            marque.setOpaque(false);
            marque.setBorder(BorderFactory.createEmptyBorder(24, 22, 22, 18));
            JLabel symbole = new JLabel("◇");
            symbole.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 42));
            symbole.setForeground(EMERALD);
            JLabel nom = new JLabel("PLACE DE MARCHÉ");
            nom.setFont(new Font("Segoe UI", Font.BOLD, 15));
            nom.setForeground(Color.WHITE);
            JLabel sousNom = new JLabel("MULTI-VENDEURS");
            sousNom.setFont(new Font("Segoe UI", Font.BOLD, 9));
            sousNom.setForeground(new Color(133, 217, 202));
            marque.add(symbole);
            marque.add(Box.createVerticalStrut(7));
            marque.add(nom);
            marque.add(Box.createVerticalStrut(3));
            marque.add(sousNom);
            sidebar.add(marque, BorderLayout.NORTH);

            JPanel boutons = new JPanel();
            boutons.setLayout(new BoxLayout(boutons, BoxLayout.Y_AXIS));
            boutons.setOpaque(false);
            boutons.setBorder(BorderFactory.createEmptyBorder(8, 8, 14, 7));
            boutons.add(titreSection("ESPACE DE TRAVAIL"));
            ajouterBouton(boutons, "⌂   Tableau de bord", () -> afficherTableauDeBord(), true);
            if (utilisateur.getRole() == Role.CLIENT) {
                ajouterActionsClient(boutons);
            } else if (utilisateur.getRole() == Role.VENDEUR) {
                ajouterActionsVendeur(boutons);
            } else if (utilisateur.getRole() == Role.ADMIN) {
                ajouterActionsAdministrateur(boutons);
            }

            JScrollPane navScroll = new JScrollPane(boutons);
            navScroll.setBorder(null);
            navScroll.setOpaque(false);
            navScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            navScroll.getViewport().setOpaque(false);
            navScroll.getVerticalScrollBar().setUnitIncrement(16);
            sidebar.add(navScroll, BorderLayout.CENTER);

            JPanel profil = new JPanel();
            profil.setLayout(new BoxLayout(profil, BoxLayout.Y_AXIS));
            profil.setOpaque(false);
            profil.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(62, 80, 106)),
                    BorderFactory.createEmptyBorder(14, 18, 17, 18)));
            JLabel nomUtilisateur = new JLabel("●  " + utilisateur.getNom());
            nomUtilisateur.setFont(new Font("Segoe UI", Font.BOLD, 12));
            nomUtilisateur.setForeground(Color.WHITE);
            JLabel role = new JLabel(roleLibelle(utilisateur.getRole()));
            role.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            role.setForeground(new Color(171, 188, 207));
            profil.add(nomUtilisateur);
            profil.add(Box.createVerticalStrut(4));
            profil.add(role);
            sidebar.add(profil, BorderLayout.SOUTH);
            add(sidebar, BorderLayout.WEST);

            JPanel topbar = new JPanel(new BorderLayout());
            topbar.setBackground(SURFACE);
            topbar.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                    BorderFactory.createEmptyBorder(15, 26, 15, 26)));
            JLabel fil = new JLabel("PLACE DE MARCHÉ   /   " + roleLibelle(utilisateur.getRole()).toUpperCase());
            fil.setFont(new Font("Segoe UI", Font.BOLD, 10));
            fil.setForeground(MUTED);
            JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
            droite.setOpaque(false);
            JLabel session = new JLabel("Connecté : " + utilisateur.getNom());
            session.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            session.setForeground(TEXT);
            droite.add(session);
            topbar.add(fil, BorderLayout.WEST);
            topbar.add(droite, BorderLayout.EAST);
            add(topbar, BorderLayout.NORTH);
        }

        private void ajouterResultats() {
            zoneResultat.setEditable(false);
            zoneResultat.setLineWrap(true);
            zoneResultat.setWrapStyleWord(true);
            zoneResultat.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            zoneResultat.setForeground(TEXT);
            zoneResultat.setBackground(SURFACE);
            zoneResultat.setMargin(new java.awt.Insets(20, 22, 20, 22));

            JPanel contenu = new JPanel(new BorderLayout(0, 18));
            contenu.setBackground(BACKGROUND);
            contenu.setBorder(BorderFactory.createEmptyBorder(25, 28, 20, 28));

            JPanel intro = new JPanel();
            intro.setOpaque(false);
            intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));
            JLabel fil = new JLabel("ESPACE PERSONNEL  /  " + roleLibelle(utilisateur.getRole()).toUpperCase());
            fil.setFont(new Font("Segoe UI", Font.BOLD, 10));
            fil.setForeground(EMERALD_DARK);
            JLabel titre = new JLabel("Tableau de bord");
            titre.setFont(new Font("Segoe UI", Font.BOLD, 29));
            titre.setForeground(NAVY);
            JLabel sousTitre = new JLabel("Retrouvez vos activités et accédez rapidement aux fonctionnalités de la plateforme.");
            sousTitre.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            sousTitre.setForeground(MUTED);
            intro.add(fil);
            intro.add(Box.createVerticalStrut(8));
            intro.add(titre);
            intro.add(Box.createVerticalStrut(5));
            intro.add(sousTitre);

            JPanel hero = new JPanel(new BorderLayout());
            hero.setBackground(NAVY);
            hero.setBorder(BorderFactory.createEmptyBorder(22, 25, 22, 25));
            JPanel heroText = new JPanel();
            heroText.setOpaque(false);
            heroText.setLayout(new BoxLayout(heroText, BoxLayout.Y_AXIS));
            JLabel bonjour = new JLabel("Bonjour " + utilisateur.getNom() + " !");
            bonjour.setFont(new Font("Segoe UI", Font.BOLD, 25));
            bonjour.setForeground(Color.WHITE);
            JLabel description = new JLabel("Votre activité sur la place de marché, au même endroit.");
            description.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            description.setForeground(new Color(217, 226, 239));
            heroText.add(bonjour);
            heroText.add(Box.createVerticalStrut(5));
            heroText.add(description);
            JLabel roleBadge = new JLabel(roleLibelle(utilisateur.getRole()).toUpperCase());
            roleBadge.setFont(new Font("Segoe UI", Font.BOLD, 10));
            roleBadge.setForeground(new Color(10, 48, 54));
            roleBadge.setOpaque(true);
            roleBadge.setBackground(new Color(98, 225, 193));
            roleBadge.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            hero.add(heroText, BorderLayout.CENTER);
            hero.add(roleBadge, BorderLayout.EAST);

            JPanel resultatsPanel = new JPanel(new BorderLayout(0, 10));
            resultatsPanel.setBackground(SURFACE);
            resultatsPanel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER),
                    BorderFactory.createEmptyBorder(18, 19, 18, 19)));
            JLabel titreResultats = new JLabel("APERÇU DE VOTRE ACTIVITÉ");
            titreResultats.setFont(new Font("Segoe UI", Font.BOLD, 11));
            titreResultats.setForeground(NAVY);
            JScrollPane defilement = new JScrollPane(zoneResultat);
            defilement.setBorder(BorderFactory.createLineBorder(BORDER));
            defilement.getViewport().setBackground(SURFACE);
            resultatsPanel.add(titreResultats, BorderLayout.NORTH);
            resultatsPanel.add(defilement, BorderLayout.CENTER);

            contenu.add(intro, BorderLayout.NORTH);
            JPanel centre = new JPanel(new BorderLayout(0, 18));
            centre.setOpaque(false);
            centre.add(hero, BorderLayout.NORTH);
            centre.add(resultatsPanel, BorderLayout.CENTER);
            contenu.add(centre, BorderLayout.CENTER);
            add(contenu, BorderLayout.CENTER);
        }

        private void ajouterDeconnexion() {
            JPanel pied = new JPanel(new BorderLayout());
            pied.setBackground(SURFACE);
            pied.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                    BorderFactory.createEmptyBorder(9, 24, 9, 22)));
            JLabel mention = new JLabel("Place de marché multi-vendeurs  ·  Espace sécurisé");
            mention.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            mention.setForeground(MUTED);
            JButton bouton = new JButton("Déconnexion");
            styliserBouton(bouton, NAVY, Color.WHITE);
            bouton.addActionListener(e -> {
                new LoginFrame().setVisible(true);
                dispose();
            });
            pied.add(mention, BorderLayout.WEST);
            pied.add(bouton, BorderLayout.EAST);
            add(pied, BorderLayout.SOUTH);
        }

        private void ajouterBouton(JPanel panneau, String texte,
                Action action, boolean actualiser) {
            JButton bouton = new JButton(texte);
            bouton.setHorizontalAlignment(SwingConstants.LEFT);
            bouton.setMaximumSize(new Dimension(212, 42));
            bouton.setPreferredSize(new Dimension(212, 42));
            bouton.setAlignmentX(Component.LEFT_ALIGNMENT);
            Color fond = texte.contains("Tableau de bord") ? EMERALD : NAVY;
            Color premierPlan = texte.contains("Tableau de bord") ? NAVY : new Color(235, 241, 248);
            bouton.setFont(new Font("Segoe UI", Font.BOLD, 12));
            bouton.setBackground(fond);
            bouton.setForeground(premierPlan);
            bouton.setFocusPainted(false);
            bouton.setOpaque(true);
            bouton.setBorder(BorderFactory.createEmptyBorder(10, 11, 10, 8));
            bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
            panneau.add(Box.createVerticalStrut(4));
        }

        private void ajouterGroupe(JPanel panneau, String titre) {
            panneau.add(titreSection(titre));
        }

        private void afficherListe(List<String> lignes) {
            if (lignes == null || lignes.isEmpty()) {
                zoneResultat.setText("Aucun résultat à afficher.");
            } else {
                zoneResultat.setText(String.join("\n", lignes));
            }
            zoneResultat.setCaretPosition(0);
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
                List<String> offresPanier = panier.consulter(utilisateur);
                List<String> liste = commandes.mesCommandes(utilisateur);
                StringBuilder texte = new StringBuilder("TABLEAU DE BORD CLIENT\n\n");
                texte.append("Offres dans le panier : ").append(offresPanier.size()).append("\n");
                texte.append("Commandes : ").append(liste.size()).append("\n\n");
                texte.append(String.join("\n", liste));
                zoneResultat.setText(texte.toString());
            }
        }

        /** Prépare un aperçu puis imprime le document métier adapté au rôle. */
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
                String[] choix = {"Bon de préparation", "Étiquette d'expédition", "Relevé vendeur"};
                type = (String) JOptionPane.showInputDialog(this,
                        "Choisissez le document", "Impression", JOptionPane.QUESTION_MESSAGE,
                        null, choix, choix[0]);
                if (type == null) return;
                if ("Relevé vendeur".equals(type)) {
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
                    if ("Bon de préparation".equals(type)) {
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
            contenu.append("\nDocument émis par la place de marché multi-vendeurs.");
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
            ajouterGroupe(boutons, "DÉCOUVRIR LE CATALOGUE");
            ajouterBouton(boutons, "Rechercher des offres", () -> rechercherOffres(), false);
            ajouterBouton(boutons, "Filtres du catalogue", () ->
                    afficherListe(recherche.facettes(utilisateur)), false);
            ajouterBouton(boutons, "Parcourir les offres", () ->
                    afficherListe(panier.offresDisponibles(utilisateur)), false);
            ajouterGroupe(boutons, "MON PANIER");
            ajouterBouton(boutons, "Voir mon panier", () ->
                    afficherListe(panier.consulter(utilisateur)), false);

            ajouterBouton(boutons, "Ajouter au panier", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre publiée");
                Integer quantite = demanderNombre(this, "Quantité à ajouter");
                if (idOffre != null && quantite != null) {
                    panier.ajouter(utilisateur, idOffre, quantite);
                    afficherMessage(this, "Offre ajoutée au panier.");
                }
            }, true);

            ajouterBouton(boutons, "Modifier une quantité", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre publiée");
                Integer quantite = demanderNombre(this, "Nouvelle quantité (0 pour retirer)");
                if (idOffre != null && quantite != null) {
                    panier.modifier(utilisateur, idOffre, quantite);
                }
            }, true);

            ajouterBouton(boutons, "Retirer une offre", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre publiée");
                if (idOffre != null) {
                    panier.retirer(utilisateur, idOffre);
                }
            }, true);

            ajouterBouton(boutons, "Ajouter une adresse", () -> ajouterAdresse(), true);
            ajouterBouton(boutons, "Créer une commande", () -> creerCommande(), false);
            ajouterGroupe(boutons, "COMMANDES ET PAIEMENTS");
            ajouterBouton(boutons, "Mes commandes", () ->
                    afficherListe(commandes.mesCommandes(utilisateur)), false);
            ajouterBouton(boutons, "Annuler une commande", () -> annulerCommande(), true);
            ajouterBouton(boutons, "Payer une commande", () -> payerCommande(), false);
            ajouterBouton(boutons, "Rembourser une commande", () -> rembourserCommande(), false);
            ajouterGroupe(boutons, "LIVRAISON ET AVIS");
            ajouterBouton(boutons, "Suivre mes colis", () -> suivreCommande(), false);
            ajouterBouton(boutons, "Laisser un avis", () -> deposerAvis(), true);
            ajouterBouton(boutons, "Consulter les avis", () -> voirAvis(), false);
            ajouterGroupe(boutons, "DEVENIR VENDEUR");
            ajouterBouton(boutons, "Ouvrir une boutique", () ->
                    demanderOuvertureBoutique(), true);
            ajouterGroupe(boutons, "DOCUMENTS");
            ajouterBouton(boutons, "Imprimer une facture", () -> imprimerDocument(), false);
        }

        private void rechercherOffres() throws Exception {
            String motCle = demanderTexte(this, "Nom du produit ou mot-clé (facultatif)");
            String categorieTexte = demanderTexte(this, "Identifiant de catégorie (facultatif)");
            String minimumTexte = demanderTexte(this, "Prix minimum (facultatif)");
            String maximumTexte = demanderTexte(this, "Prix maximum (facultatif)");
            String etat = demanderTexte(this, "État de l'offre : NEUF ou OCCASION (facultatif)");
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
            Long idProduit = demanderId(this, "Identifiant de la fiche produit");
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
                    this, champs, "Demander l'ouverture d'une boutique", JOptionPane.OK_CANCEL_OPTION);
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
            ajouterGroupe(boutons, "MA BOUTIQUE ET MES OFFRES");
            ajouterBouton(boutons, "Voir mes offres publiées", () ->
                    afficherListe(offres.mesOffres(utilisateur)), false);
            ajouterBouton(boutons, "Publier une offre", () -> publierOffre(), true);
            ajouterBouton(boutons, "Modifier le stock", () -> {
                Long idOffre = demanderId(this, "Identifiant de l'offre publiée");
                Integer stock = demanderNombre(this, "Nouveau stock physique");
                if (idOffre != null && stock != null) {
                    offres.ajusterStock(utilisateur, idOffre, stock);
                }
            }, true);
            ajouterBouton(boutons, "Désactiver une offre", () -> changerEtatOffre(false), true);
            ajouterBouton(boutons, "Réactiver une offre", () -> changerEtatOffre(true), true);
            ajouterGroupe(boutons, "SOUS-COMMANDES ET LIVRAISONS");
            ajouterBouton(boutons, "Mes sous-commandes", () ->
                    afficherListe(commandes.commandesDeMaBoutique(utilisateur)), false);
            ajouterBouton(boutons, "Créer une expédition", () -> creerExpedition(), false);
            ajouterBouton(boutons, "Mettre à jour le suivi", () -> mettreAJourSuivi(), false);
            ajouterGroupe(boutons, "COMMISSIONS ET DOCUMENTS");
            ajouterBouton(boutons, "Imprimer un document vendeur", () -> imprimerDocument(), false);
        }

        private void publierOffre() throws Exception {
            long idBoutique = offres.maBoutique(utilisateur);
            if (idBoutique < 1) {
                throw new IllegalStateException("Aucune boutique n'est associée à ce compte vendeur.");
            }

            Long idProduit = demanderId(this, "Identifiant de la fiche produit");
            String prixTexte = demanderTexte(this, "Prix en FCFA");
            Integer stock = demanderNombre(this, "Stock physique");
            Integer seuil = demanderNombre(this, "Seuil d'alerte du stock");
            if (idProduit == null || prixTexte == null || stock == null || seuil == null) {
                return;
            }

            Etat etat = (Etat) JOptionPane.showInputDialog(this, "État de l'offre (état du produit vendu)",
                    "Publier une offre", JOptionPane.QUESTION_MESSAGE, null,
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
            Long idOffre = demanderId(this, "Identifiant de l'offre publiée");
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
            ajouterGroupe(boutons, "MODÉRATION DES BOUTIQUES");
            ajouterBouton(boutons, "Boutiques à valider", () ->
                    afficherListe(boutiques.boutiquesEnAttente(utilisateur)), false);
            ajouterBouton(boutons, "Valider une boutique", () ->
                    changerStatutBoutique(StatutBoutique.VALIDEE), true);
            ajouterBouton(boutons, "Suspendre une boutique", () ->
                    changerStatutBoutique(StatutBoutique.SUSPENDUE), true);
            ajouterGroupe(boutons, "CATALOGUE ET RÉFÉRENTIEL");
            ajouterBouton(boutons, "Créer une catégorie", () -> creerCategorie(), true);
            ajouterBouton(boutons, "Créer une fiche produit", () -> creerProduit(), true);
            ajouterBouton(boutons, "Consulter les catégories", () ->
                    afficherListe(catalogue.categories(utilisateur)), false);
            ajouterBouton(boutons, "Consulter les fiches produit", () ->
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
                    "Nom de la fiche produit", nom,
                    "Description", description,
                    "Marque", marque,
                    "Identifiant de la catégorie", idCategorie
            };
            int choix = JOptionPane.showConfirmDialog(
                    this, champs, "Créer une fiche produit", JOptionPane.OK_CANCEL_OPTION);
            if (choix != JOptionPane.OK_OPTION) {
                return;
            }
            Produit produit = new Produit();
            produit.setNom(nom.getText());
            produit.setDescription(description.getText());
            produit.setMarque(marque.getText());
            produit.setIdCategorie(Long.parseLong(idCategorie.getText().trim()));
            long id = catalogue.creerProduit(utilisateur, produit);
            afficherMessage(this, "Fiche produit créée. Référence : " + id);
        }
    }

    private interface Action {
        void executer() throws Exception;
    }
}
