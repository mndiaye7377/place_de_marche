package ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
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

/** Interface Swing de la place de marché multi-vendeurs. */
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
    private static final NumberFormat FCFA = NumberFormat.getIntegerInstance(Locale.FRANCE);

    private Application() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            DesignSystem.apply();
            UIManager.put("OptionPane.background", DesignSystem.SURFACE);
            UIManager.put("Panel.background", DesignSystem.SURFACE);
            UIManager.put("OptionPane.messageForeground", DesignSystem.TEXT);
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                DesignSystem.apply();
            } catch (Exception ignored) {
                // La palette personnalisée reste utilisable avec le thème Swing courant.
            }

            try {
                commandes.expirerCommandes();
            } catch (Exception e) {
                System.err.println("Vérification des commandes : " + e.getMessage());
            }
            Timer expiration = new Timer(60_000, e -> {
                try {
                    commandes.expirerCommandes();
                } catch (Exception erreur) {
                    System.err.println("Vérification des commandes : " + erreur.getMessage());
                }
            });
            expiration.start();
            new LoginFrame().setVisible(true);
        });
    }

    private static String fcfa(BigDecimal montant) {
        if (montant == null) return "0 FCFA";
        return FCFA.format(montant) + " FCFA";
    }

    private static void message(Component parent, String texte) {
        JOptionPane.showMessageDialog(parent, texte, "Place de marché", JOptionPane.INFORMATION_MESSAGE);
    }

    private static void erreur(Component parent, Exception exception) {
        String detail = exception.getMessage();
        if (detail == null || detail.isBlank()) detail = "Une erreur inattendue est survenue.";
        JOptionPane.showMessageDialog(parent, detail, "Impossible de terminer l'opération", JOptionPane.ERROR_MESSAGE);
    }

    private static String demanderTexte(Component parent, String question) {
        String value = JOptionPane.showInputDialog(parent, question);
        return value == null ? null : value.trim();
    }

    private static Long demanderId(Component parent, String question) {
        String value = demanderTexte(parent, question);
        if (value == null || value.isBlank()) return null;
        return Long.valueOf(value);
    }

    private static Integer demanderNombre(Component parent, String question) {
        String value = demanderTexte(parent, question);
        if (value == null || value.isBlank()) return null;
        return Integer.valueOf(value);
    }

    private static BigDecimal demanderMontant(Component parent, String question) {
        String value = demanderTexte(parent, question);
        if (value == null || value.isBlank()) return null;
        return new BigDecimal(value.replace(" ", "").replace(',', '.'));
    }

    private static JPanel vertical(int gap) {
        JPanel panel = new JPanel() {
            private static final long serialVersionUID = 1L;
            @Override protected void addImpl(Component component, Object constraints, int index) {
                if (gap > 0 && getComponentCount() > 0) {
                    super.addImpl(Box.createVerticalStrut(gap), null, -1);
                }
                super.addImpl(component, constraints, index);
            }
        };
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(0, 0, 0, 0));
        return panel;
    }

    private static JPanel horizontal(int gap) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        panel.setOpaque(false);
        return panel;
    }

    private static JPanel paddedSurface() {
        JPanel panel = DesignSystem.surface(16);
        panel.setLayout(new BorderLayout(12, 12));
        panel.setBorder(new EmptyBorder(18, 20, 18, 20));
        return panel;
    }

    private static JLabel fieldLabel(String text) {
        return DesignSystem.label(text, 12, true, DesignSystem.MUTED);
    }

    private static JPanel formField(String caption, JComponent field) {
        JPanel panel = vertical(5);
        panel.add(fieldLabel(caption.toUpperCase(Locale.ROOT)));
        panel.add(field);
        return panel;
    }

    private static class LoginFrame extends JFrame {
        private static final long serialVersionUID = 1L;
        private final JTextField email = DesignSystem.field(22);
        private final JPasswordField password = DesignSystem.passwordField(22);

        LoginFrame() {
            setTitle("Place de marché multi-vendeurs");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1080, 720);
            setMinimumSize(new Dimension(920, 640));
            setLocationRelativeTo(null);
            getContentPane().setBackground(DesignSystem.BACKGROUND);
            setLayout(new GridLayout(1, 2, 0, 0));
            add(buildBrandPanel());
            add(buildLoginPanel());
        }

        private JPanel buildBrandPanel() {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBackground(DesignSystem.NAVY);
            panel.setBorder(new EmptyBorder(48, 48, 42, 48));

            JPanel brand = vertical(0);
            JPanel mark = DesignSystem.tinted(DesignSystem.TEAL, 18);
            mark.setPreferredSize(new Dimension(60, 60));
            mark.setMaximumSize(new Dimension(60, 60));
            mark.setLayout(new BorderLayout());
            JLabel glyph = DesignSystem.label("M", 30, true, Color.WHITE);
            glyph.setHorizontalAlignment(SwingConstants.CENTER);
            mark.add(glyph);
            brand.add(mark);
            brand.add(Box.createVerticalStrut(26));
            brand.add(DesignSystem.label("PLACE DE MARCHÉ", 24, true, Color.WHITE));
            brand.add(Box.createVerticalStrut(6));
            brand.add(DesignSystem.label("MULTI-VENDEURS", 12, true, new Color(154, 174, 201)));
            brand.add(Box.createVerticalStrut(38));
            brand.add(DesignSystem.label("Une plateforme.", 27, true, Color.WHITE));
            brand.add(DesignSystem.label("Plusieurs boutiques.", 27, true, Color.WHITE));
            brand.add(DesignSystem.label("Une expérience d'achat.", 27, true, Color.WHITE));

            JPanel bullets = vertical(16);
            bullets.add(Box.createVerticalStrut(30));
            bullets.add(brandBullet("01", "Un catalogue partagé", "Découvrez les produits proposés par plusieurs vendeurs."));
            bullets.add(Box.createVerticalStrut(16));
            bullets.add(brandBullet("02", "Un panier commun", "Regroupez vos achats dans une seule commande."));
            bullets.add(Box.createVerticalStrut(16));
            bullets.add(brandBullet("03", "Un suivi par boutique", "Chaque vendeur prépare et expédie sa sous-commande."));

            JLabel footer = DesignSystem.label("JAVA DESKTOP  ·  MYSQL  ·  JDBC", 11, true, new Color(128, 149, 177));
            panel.add(brand, BorderLayout.NORTH);
            panel.add(bullets, BorderLayout.CENTER);
            panel.add(footer, BorderLayout.SOUTH);
            return panel;
        }

        private JPanel brandBullet(String number, String title, String description) {
            JPanel row = new JPanel(new BorderLayout(14, 0));
            row.setOpaque(false);
            JLabel n = DesignSystem.label(number, 13, true, new Color(89, 221, 190));
            n.setPreferredSize(new Dimension(30, 24));
            row.add(n, BorderLayout.WEST);
            JPanel text = vertical(4);
            text.add(DesignSystem.label(title, 15, true, Color.WHITE));
            text.add(DesignSystem.label(description, 12, false, new Color(177, 191, 211)));
            row.add(text, BorderLayout.CENTER);
            return row;
        }

        private JPanel buildLoginPanel() {
            JPanel outer = new JPanel(new GridBagCenterLayout());
            outer.setBackground(DesignSystem.BACKGROUND);
            JPanel card = DesignSystem.surface(20);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(new EmptyBorder(42, 42, 38, 42));
            card.setPreferredSize(new Dimension(440, 530));

            card.add(DesignSystem.label("Bienvenue", 29, true, DesignSystem.TEXT));
            card.add(Box.createVerticalStrut(7));
            card.add(DesignSystem.label("Connectez-vous à votre espace de travail.", 13, false, DesignSystem.MUTED));
            card.add(Box.createVerticalStrut(34));
            card.add(formField("Adresse e-mail", email));
            card.add(Box.createVerticalStrut(18));
            card.add(formField("Mot de passe", password));
            card.add(Box.createVerticalStrut(26));

            JButton signIn = DesignSystem.button("Se connecter  →", DesignSystem.Kind.PRIMARY);
            signIn.setAlignmentX(Component.LEFT_ALIGNMENT);
            signIn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            signIn.addActionListener(e -> connecter());
            card.add(signIn);
            card.add(Box.createVerticalStrut(16));

            JButton create = DesignSystem.button("Créer un compte client", DesignSystem.Kind.GHOST);
            create.setAlignmentX(Component.LEFT_ALIGNMENT);
            create.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            create.addActionListener(e -> inscrire());
            card.add(create);
            card.add(Box.createVerticalStrut(14));
            JButton visitor = new JButton("Continuer en tant que visiteur");
            visitor.setFont(new Font("Segoe UI", Font.BOLD, 12));
            visitor.setForeground(DesignSystem.TEAL_DARK);
            visitor.setBorderPainted(false);
            visitor.setContentAreaFilled(false);
            visitor.setFocusPainted(false);
            visitor.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            visitor.setAlignmentX(Component.LEFT_ALIGNMENT);
            visitor.addActionListener(e -> new VisiteurFrame().setVisible(true));
            card.add(visitor);
            card.add(Box.createVerticalGlue());
            card.add(DesignSystem.label("Accès réservé aux comptes autorisés selon leur rôle.", 11, false, DesignSystem.MUTED));
            outer.add(card);
            return outer;
        }

        private void connecter() {
            try {
                Utilisateur utilisateur = auth.connecter(email.getText().trim(), new String(password.getPassword()));
                new MainFrame(utilisateur).setVisible(true);
                dispose();
            } catch (Exception ex) {
                erreur(this, ex);
            }
        }

        private void inscrire() {
            JTextField nom = DesignSystem.field(24);
            JTextField mail = DesignSystem.field(24);
            JTextField telephone = DesignSystem.field(24);
            JPasswordField pass = DesignSystem.passwordField(24);
            JPanel form = new JPanel(new GridLayout(4, 1, 0, 12));
            form.setBackground(DesignSystem.SURFACE);
            form.add(formField("Nom complet", nom));
            form.add(formField("Adresse e-mail", mail));
            form.add(formField("Téléphone", telephone));
            form.add(formField("Mot de passe", pass));
            int choice = JOptionPane.showConfirmDialog(this, form, "Créer votre compte client",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            try {
                auth.inscrire(nom.getText().trim(), mail.getText().trim(),
                        new String(pass.getPassword()), telephone.getText().trim());
                message(this, "Votre compte est créé. Vous pouvez maintenant vous connecter.");
            } catch (Exception ex) {
                erreur(this, ex);
            }
        }
    }

    /** Layout centralisant un composant avec des marges homogènes. */
    private static final class GridBagCenterLayout implements java.awt.LayoutManager {
        @Override public void addLayoutComponent(String name, Component comp) {}
        @Override public void removeLayoutComponent(Component comp) {}
        @Override public Dimension preferredLayoutSize(java.awt.Container parent) {
            if (parent.getComponentCount() == 0) return new Dimension(520, 580);
            Dimension d = parent.getComponent(0).getPreferredSize();
            return new Dimension(d.width + 48, d.height + 48);
        }
        @Override public Dimension minimumLayoutSize(java.awt.Container parent) { return new Dimension(400, 400); }
        @Override public void layoutContainer(java.awt.Container parent) {
            if (parent.getComponentCount() == 0) return;
            Component child = parent.getComponent(0);
            Dimension pref = child.getPreferredSize();
            int w = Math.min(pref.width, parent.getWidth() - 48);
            int h = Math.min(pref.height, parent.getHeight() - 48);
            child.setBounds((parent.getWidth() - w) / 2, (parent.getHeight() - h) / 2, w, h);
        }
    }

    /** Catalogue public sans authentification. */
    private static class VisiteurFrame extends JFrame {
        private static final long serialVersionUID = 1L;
        private static final int PAGE_SIZE = 10;
        private final JTextField search = DesignSystem.field(28);
        private final JPanel results = vertical(10);
        private final JLabel count = DesignSystem.muted("Chargement du catalogue…");
        private JLabel pageLabel;
        private int page = 0;
        private int total = 0;
        private String keyword = "";
        private Long categoryId;
        private BigDecimal minPrice;
        private BigDecimal maxPrice;
        private String condition = "";
        private String brand = "";

        VisiteurFrame() {
            setTitle("Catalogue public — Place de marché");
            setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            setSize(1220, 820);
            setMinimumSize(new Dimension(980, 700));
            setLocationRelativeTo(null);
            getContentPane().setBackground(DesignSystem.BACKGROUND);
            setLayout(new BorderLayout());
            add(buildHeader(), BorderLayout.NORTH);
            add(buildBody(), BorderLayout.CENTER);
            afficherPage();
        }

        private JPanel buildHeader() {
            JPanel header = new JPanel(new BorderLayout(18, 0));
            header.setBackground(DesignSystem.NAVY);
            header.setBorder(new EmptyBorder(18, 30, 18, 30));
            JLabel brand = DesignSystem.label("◈  PLACE DE MARCHÉ", 17, true, Color.WHITE);
            header.add(brand, BorderLayout.WEST);
            JPanel right = horizontal(10);
            JButton login = DesignSystem.button("Se connecter", DesignSystem.Kind.PRIMARY);
            JButton register = DesignSystem.button("Créer un compte", DesignSystem.Kind.GHOST);
            login.addActionListener(e -> { new LoginFrame().setVisible(true); dispose(); });
            register.addActionListener(e -> { new LoginFrame().setVisible(true); dispose(); });
            right.add(login);
            right.add(register);
            header.add(right, BorderLayout.EAST);
            return header;
        }

        private JPanel buildBody() {
            JPanel body = new JPanel(new BorderLayout(20, 18));
            body.setBackground(DesignSystem.BACKGROUND);
            body.setBorder(new EmptyBorder(28, 34, 28, 34));

            JPanel hero = DesignSystem.tinted(DesignSystem.NAVY, 18);
            hero.setLayout(new BorderLayout(12, 8));
            hero.setBorder(new EmptyBorder(28, 30, 26, 30));
            JPanel heroText = vertical(8);
            heroText.add(DesignSystem.label("Explorez les boutiques et leurs offres", 25, true, Color.WHITE));
            heroText.add(DesignSystem.label("Comparez les vendeurs, trouvez le bon produit et commandez en un seul panier.",
                    13, false, new Color(194, 207, 226)));
            hero.add(heroText, BorderLayout.CENTER);
            body.add(hero, BorderLayout.NORTH);

            JPanel catalogue = DesignSystem.surface(16);
            catalogue.setLayout(new BorderLayout(12, 14));
            catalogue.setBorder(new EmptyBorder(20, 22, 18, 22));
            JPanel toolbar = new JPanel(new BorderLayout(12, 0));
            toolbar.setOpaque(false);
            JPanel searchLine = horizontal(8);
            search.setPreferredSize(new Dimension(390, 42));
            JButton searchButton = DesignSystem.button("Rechercher", DesignSystem.Kind.PRIMARY);
            JButton filterButton = DesignSystem.button("Filtres", DesignSystem.Kind.GHOST);
            JButton facetsButton = DesignSystem.button("Voir les facettes", DesignSystem.Kind.GHOST);
            searchButton.addActionListener(e -> {
                keyword = search.getText().trim(); page = 0; afficherPage();
            });
            search.addActionListener(e -> { keyword = search.getText().trim(); page = 0; afficherPage(); });
            filterButton.addActionListener(e -> ouvrirFiltres());
            facetsButton.addActionListener(e -> afficherFacettes());
            searchLine.add(search);
            searchLine.add(searchButton);
            searchLine.add(filterButton);
            searchLine.add(facetsButton);
            toolbar.add(searchLine, BorderLayout.WEST);
            toolbar.add(count, BorderLayout.EAST);
            catalogue.add(toolbar, BorderLayout.NORTH);

            JScrollPane scroller = new JScrollPane(results);
            scroller.setBorder(BorderFactory.createEmptyBorder());
            scroller.getViewport().setBackground(DesignSystem.BACKGROUND);
            catalogue.add(scroller, BorderLayout.CENTER);

            JPanel paging = horizontal(10);
            JButton previous = DesignSystem.button("← Précédent", DesignSystem.Kind.GHOST);
            JButton next = DesignSystem.button("Suivant →", DesignSystem.Kind.GHOST);
            pageLabel = DesignSystem.label("Page 1", 12, true, DesignSystem.MUTED);
            previous.addActionListener(e -> { if (page > 0) { page--; afficherPage(); } });
            next.addActionListener(e -> { if ((page + 1) * PAGE_SIZE < total) { page++; afficherPage(); } });
            paging.add(previous);
            paging.add(pageLabel);
            paging.add(next);
            catalogue.add(paging, BorderLayout.SOUTH);
            body.add(catalogue, BorderLayout.CENTER);
            return body;
        }

        private void afficherFacettes() {
            try {
                List<String> facets = recherche.facettesVisiteur();
                afficherLignesDialogue("Facettes du catalogue", facets);
            } catch (Exception ex) { erreur(this, ex); }
        }

        private void ouvrirFiltres() {
            JTextField category = DesignSystem.field(16);
            JTextField min = DesignSystem.field(16);
            JTextField max = DesignSystem.field(16);
            JTextField state = DesignSystem.field(16);
            JTextField maker = DesignSystem.field(16);
            JPanel fields = new JPanel(new GridLayout(5, 1, 0, 9));
            fields.setBackground(DesignSystem.SURFACE);
            fields.add(formField("ID catégorie (facultatif)", category));
            fields.add(formField("Prix minimum en FCFA", min));
            fields.add(formField("Prix maximum en FCFA", max));
            fields.add(formField("État : NEUF / OCCASION", state));
            fields.add(formField("Marque", maker));
            int choice = JOptionPane.showConfirmDialog(this, fields, "Filtrer le catalogue",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            try {
                categoryId = category.getText().isBlank() ? null : Long.valueOf(category.getText().trim());
                minPrice = min.getText().isBlank() ? null : new BigDecimal(min.getText().trim().replace(',', '.'));
                maxPrice = max.getText().isBlank() ? null : new BigDecimal(max.getText().trim().replace(',', '.'));
                condition = state.getText().trim().toUpperCase(Locale.ROOT);
                brand = maker.getText().trim();
                keyword = "";
                search.setText("");
                page = 0;
                afficherPage();
            } catch (Exception ex) { erreur(this, ex); }
        }

        private void renderVisitorRows(List<String> rows, String emptyMessage) {
            results.removeAll();
            if (rows == null || rows.isEmpty()) {
                JPanel empty = DesignSystem.tinted(new Color(247, 249, 252), 12);
                empty.setLayout(new BorderLayout());
                empty.setBorder(new EmptyBorder(22, 18, 22, 18));
                empty.add(DesignSystem.muted(emptyMessage), BorderLayout.CENTER);
                results.add(empty);
            } else {
                int index = 0;
                for (String line : rows) {
                    JPanel row = DesignSystem.surface(11);
                    row.setLayout(new BorderLayout(14, 0));
                    row.setBorder(new EmptyBorder(13, 15, 13, 15));
                    JPanel marker = DesignSystem.tinted(new Color(235, 247, 244), 9);
                    marker.setPreferredSize(new Dimension(42, 42));
                    marker.setLayout(new BorderLayout());
                    JLabel number = DesignSystem.label(String.format(Locale.ROOT, "%02d", ++index), 11, true, DesignSystem.TEAL_DARK);
                    number.setHorizontalAlignment(SwingConstants.CENTER);
                    marker.add(number);
                    row.add(marker, BorderLayout.WEST);
                    String[] parts = line.split("\\s+\\|\\s+", 2);
                    JPanel details = vertical(4);
                    details.add(DesignSystem.label(parts[0], 14, true, DesignSystem.TEXT));
                    if (parts.length > 1) details.add(DesignSystem.label(parts[1], 11, false, DesignSystem.MUTED));
                    row.add(details, BorderLayout.CENTER);
                    row.setPreferredSize(new Dimension(1000, 72));
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
                    row.setAlignmentX(Component.LEFT_ALIGNMENT);
                    results.add(row);
                }
            }
            results.revalidate();
            results.repaint();
        }

        private void afficherPage() {
            try {
                List<String> rows = recherche.rechercherVisiteur(keyword, categoryId, minPrice, maxPrice,
                        condition, brand, page, PAGE_SIZE);
                total = recherche.compterOffresVisiteur(keyword, categoryId, minPrice, maxPrice, condition, brand);
                renderVisitorRows(rows, "Aucune offre ne correspond à votre recherche.");
                count.setText(total + " offre(s) disponible(s)");
                pageLabel.setText("Page " + (page + 1) + " / " + Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE));
            } catch (Exception ex) {
                renderVisitorRows(List.of(), "Le catalogue est momentanément indisponible. Vérifiez la connexion à la base de données.");
                count.setText("Connexion au catalogue indisponible");
            }
        }
    }

    private static void afficherLignesDialogue(String title, List<String> rows) {
        JTextArea area = new JTextArea(String.join("\n", rows), 18, 56);
        area.setEditable(false);
        area.setFont(DesignSystem.BODY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JOptionPane.showMessageDialog(null, new JScrollPane(area), title, JOptionPane.INFORMATION_MESSAGE);
    }

    /** Fenêtre de travail commune, avec navigation adaptée au rôle connecté. */
    private static class MainFrame extends JFrame {
        private static final long serialVersionUID = 1L;
        private final transient Utilisateur utilisateur;
        private final JPanel sidebar = new JPanel();
        private final JPanel workspace = new JPanel(new BorderLayout());
        private final JPanel topbar = new JPanel(new BorderLayout());
        private final JPanel pageHost = new JPanel(new CardLayout());
        private final CardLayout pageLayout = (CardLayout) pageHost.getLayout();
        private final transient List<JButton> navigationButtons = new ArrayList<>();
        private JPanel currentRows;
        private transient DataLoader currentLoader;
        private String currentPage = "Tableau de bord";
        private JLabel pageTitle;
        private JLabel pageSubtitle;

        MainFrame(Utilisateur utilisateur) {
            this.utilisateur = utilisateur;
            setTitle("Place de marché multi-vendeurs");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1440, 900);
            setMinimumSize(new Dimension(1120, 740));
            setLocationRelativeTo(null);
            getContentPane().setBackground(DesignSystem.BACKGROUND);
            setLayout(new BorderLayout());
            buildSidebar();
            buildWorkspace();
            add(sidebar, BorderLayout.WEST);
            add(workspace, BorderLayout.CENTER);
            showDashboard();
        }

        private void buildSidebar() {
            sidebar.setPreferredSize(new Dimension(248, 0));
            sidebar.setBackground(DesignSystem.NAVY);
            sidebar.setLayout(new BorderLayout());
            sidebar.setBorder(new EmptyBorder(22, 16, 18, 16));

            JPanel top = vertical(0);
            JPanel logoRow = horizontal(10);
            JPanel logo = DesignSystem.tinted(DesignSystem.TEAL, 13);
            logo.setPreferredSize(new Dimension(42, 42));
            logo.setMaximumSize(new Dimension(42, 42));
            logo.setLayout(new BorderLayout());
            JLabel symbol = DesignSystem.label("M", 22, true, Color.WHITE);
            symbol.setHorizontalAlignment(SwingConstants.CENTER);
            logo.add(symbol);
            JPanel brandText = vertical(2);
            brandText.add(DesignSystem.label("PLACE DE MARCHÉ", 13, true, Color.WHITE));
            brandText.add(DesignSystem.label("MULTI-VENDEURS", 10, true, new Color(150, 169, 197)));
            logoRow.add(logo);
            logoRow.add(brandText);
            top.add(logoRow);
            top.add(Box.createVerticalStrut(32));
            JLabel section = DesignSystem.label("ESPACE DE TRAVAIL", 10, true, new Color(121, 145, 175));
            section.setBorder(new EmptyBorder(0, 8, 12, 0));
            top.add(section);

            JPanel nav = vertical(6);
            for (NavItem item : navigationForRole()) {
                JButton button = navButton(item);
                navigationButtons.add(button);
                nav.add(button);
            }
            JScrollPane navScroller = new JScrollPane(nav);
            navScroller.setBorder(BorderFactory.createEmptyBorder());
            navScroller.setOpaque(false);
            navScroller.getViewport().setOpaque(false);
            navScroller.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

            JPanel bottom = vertical(9);
            JPanel divider = new JPanel();
            divider.setBackground(new Color(49, 68, 96));
            divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
            bottom.add(divider);
            bottom.add(Box.createVerticalStrut(10));
            JLabel profileName = DesignSystem.label(truncate(utilisateur.getNom(), 23), 13, true, Color.WHITE);
            JLabel profileRole = DesignSystem.label(roleLabel(utilisateur.getRole()), 11, false, new Color(153, 171, 196));
            JPanel profile = new JPanel(new BorderLayout(10, 0));
            profile.setOpaque(false);
            JPanel avatar = DesignSystem.tinted(new Color(39, 61, 91), 24);
            avatar.setPreferredSize(new Dimension(38, 38));
            avatar.setLayout(new BorderLayout());
            JLabel initials = DesignSystem.label(initials(utilisateur.getNom()), 12, true, Color.WHITE);
            initials.setHorizontalAlignment(SwingConstants.CENTER);
            avatar.add(initials);
            JPanel texts = vertical(3);
            texts.add(profileName);
            texts.add(profileRole);
            profile.add(avatar, BorderLayout.WEST);
            profile.add(texts, BorderLayout.CENTER);
            bottom.add(profile);
            JButton logout = new JButton("↪   Se déconnecter");
            logout.setHorizontalAlignment(SwingConstants.LEFT);
            logout.setForeground(new Color(200, 213, 232));
            logout.setFont(DesignSystem.BODY_MEDIUM);
            logout.setBorder(new EmptyBorder(10, 8, 10, 8));
            logout.setContentAreaFilled(false);
            logout.setFocusPainted(false);
            logout.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            logout.addActionListener(e -> { new LoginFrame().setVisible(true); dispose(); });
            bottom.add(logout);

            sidebar.add(top, BorderLayout.NORTH);
            sidebar.add(navScroller, BorderLayout.CENTER);
            sidebar.add(bottom, BorderLayout.SOUTH);
        }

        private List<NavItem> navigationForRole() {
            List<NavItem> items = new ArrayList<>();
            items.add(new NavItem("Tableau de bord", "▦", this::showDashboard));
            if (utilisateur.getRole() == Role.CLIENT) {
                items.add(new NavItem("Catalogue", "◇", () -> openModule(clientCatalogue())));
                items.add(new NavItem("Mon panier", "▱", () -> openModule(clientPanier())));
                items.add(new NavItem("Mes commandes", "▤", () -> openModule(clientCommandes())));
                items.add(new NavItem("Livraison & avis", "↗", () -> openModule(clientLivraison())));
                items.add(new NavItem("Ma boutique", "⌂", () -> openModule(clientBoutique())));
                items.add(new NavItem("Documents", "▧", () -> openModule(clientDocuments())));
            } else if (utilisateur.getRole() == Role.VENDEUR) {
                items.add(new NavItem("Mes offres", "◇", () -> openModule(vendeurOffres())));
                items.add(new NavItem("Sous-commandes", "▤", () -> openModule(vendeurCommandes())));
                items.add(new NavItem("Expéditions & suivi", "↗", () -> openModule(vendeurExpeditions())));
                items.add(new NavItem("Relevé vendeur", "▥", () -> openModule(vendeurReleve())));
            } else {
                items.add(new NavItem("Boutiques", "⌂", () -> openModule(adminBoutiques())));
                items.add(new NavItem("Catalogue", "◇", () -> openModule(adminCatalogue())));
                items.add(new NavItem("Catégories", "▦", () -> openModule(adminCategories())));
            }
            return items;
        }

        private JButton navButton(NavItem item) {
            JButton button = new JButton(item.icon + "    " + item.title);
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setFont(new Font("Segoe UI", Font.BOLD, 13));
            button.setForeground(new Color(190, 204, 224));
            button.setBackground(DesignSystem.NAVY);
            button.setOpaque(true);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(12, 13, 12, 10));
            button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            button.addActionListener(e -> {
                item.action.run();
                selectNav(button);
            });
            return button;
        }

        private void selectNav(JButton selected) {
            for (JButton button : navigationButtons) {
                boolean active = button == selected;
                button.setBackground(active ? DesignSystem.TEAL_DARK : DesignSystem.NAVY);
                button.setForeground(active ? Color.WHITE : new Color(190, 204, 224));
            }
        }

        private void highlightCurrentNav(String title) {
            for (JButton button : navigationButtons) {
                String text = button.getText();
                if (text.endsWith(title)) selectNav(button);
            }
        }

        private void buildWorkspace() {
            workspace.setBackground(DesignSystem.BACKGROUND);
            workspace.setBorder(new EmptyBorder(0, 0, 0, 0));
            topbar.setBackground(Color.WHITE);
            topbar.setPreferredSize(new Dimension(0, 82));
            topbar.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, DesignSystem.BORDER),
                    new EmptyBorder(15, 30, 15, 30)));

            JPanel headings = vertical(3);
            JLabel crumb = DesignSystem.label("PLATEFORME   /   " + roleLabel(utilisateur.getRole()).toUpperCase(Locale.ROOT),
                    10, true, DesignSystem.MUTED);
            pageTitle = DesignSystem.label("Tableau de bord", 20, true, DesignSystem.TEXT);
            pageSubtitle = DesignSystem.label("Vue synthétique de votre activité.", 12, false, DesignSystem.MUTED);
            headings.add(crumb);
            headings.add(pageTitle);
            headings.add(pageSubtitle);
            topbar.add(headings, BorderLayout.WEST);

            JPanel topRight = horizontal(12);
            JLabel session = DesignSystem.label("●  Session active", 11, true, DesignSystem.TEAL_DARK);
            session.setBorder(new EmptyBorder(0, 0, 0, 10));
            JLabel date = DesignSystem.label(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.FRENCH)),
                    12, true, DesignSystem.MUTED);
            topRight.add(date);
            topRight.add(session);
            topbar.add(topRight, BorderLayout.EAST);

            pageHost.setOpaque(false);
            workspace.add(topbar, BorderLayout.NORTH);
            workspace.add(pageHost, BorderLayout.CENTER);
        }

        private void setTopTitle(String title, String subtitle) {
            currentPage = title;
            pageTitle.setText(title);
            pageSubtitle.setText(subtitle);
            topbar.revalidate();
            topbar.repaint();
        }

        private void showDashboard() {
            setTopTitle("Tableau de bord", dashboardSubtitle());
            JPanel page = vertical(18);
            page.setBorder(new EmptyBorder(24, 30, 30, 30));
            page.add(buildWelcomeBanner());
            page.add(buildDashboardMetrics());
            page.add(buildOperationalSummary());
            page.add(buildQuickActions());
            showContent(page);
            currentLoader = null;
        }

        private String dashboardSubtitle() {
            return switch (utilisateur.getRole()) {
                case ADMIN -> "Vue globale des boutiques, du catalogue et des commissions.";
                case VENDEUR -> "Suivez vos offres, vos sous-commandes et vos revenus.";
                case CLIENT -> "Retrouvez votre panier, vos commandes et vos livraisons.";
            };
        }

        private JPanel buildWelcomeBanner() {
            JPanel banner = DesignSystem.tinted(DesignSystem.NAVY, 18);
            banner.setLayout(new BorderLayout(20, 0));
            banner.setBorder(new EmptyBorder(24, 28, 24, 28));
            banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 154));
            banner.setPreferredSize(new Dimension(1000, 154));
            JPanel text = vertical(7);
            String hello = switch (utilisateur.getRole()) {
                case ADMIN -> "Pilotez votre place de marché.";
                case VENDEUR -> "Développez votre boutique.";
                case CLIENT -> "Vos achats, au même endroit.";
            };
            text.add(DesignSystem.label("Bonjour " + firstName(utilisateur.getNom()) + " 👋", 13, true,
                    new Color(139, 225, 207)));
            text.add(DesignSystem.label(hello, 23, true, Color.WHITE));
            text.add(DesignSystem.label(dashboardSubtitle(), 12, false, new Color(190, 205, 226)));
            banner.add(text, BorderLayout.CENTER);
            JButton action = DesignSystem.button(dashboardPrimaryAction(), DesignSystem.Kind.PRIMARY);
            action.addActionListener(e -> runDashboardAction());
            JPanel actionWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            actionWrap.setOpaque(false);
            actionWrap.add(action);
            banner.add(actionWrap, BorderLayout.EAST);
            return banner;
        }

        private String dashboardPrimaryAction() {
            return switch (utilisateur.getRole()) {
                case ADMIN -> "Examiner les boutiques";
                case VENDEUR -> "Publier une offre";
                case CLIENT -> "Parcourir le catalogue";
            };
        }

        private void runDashboardAction() {
            switch (utilisateur.getRole()) {
                case ADMIN -> openModule(adminBoutiques());
                case VENDEUR -> openModule(vendeurOffres());
                case CLIENT -> openModule(clientCatalogue());
            }
        }

        private JPanel buildDashboardMetrics() {
            JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
            cards.setOpaque(false);
            List<Metric> metrics = new ArrayList<>();
            try {
                if (utilisateur.getRole() == Role.ADMIN) {
                    List<String> rows = tableaux.administrateur(utilisateur);
                    for (String row : rows) {
                        String[] p = row.split(":", 2);
                        if (p.length == 2) metrics.add(new Metric(p[0].trim(), p[1].trim(), "Donnée de la plateforme", metrics.size() == 0 ? DesignSystem.ORANGE : DesignSystem.PURPLE));
                    }
                    if (metrics.isEmpty()) metrics.add(new Metric("État", "Aucune donnée", "Vérifiez la base", DesignSystem.BLUE));
                    metrics.add(new Metric("Périmètre", "Multi-vendeurs", "Un panier, plusieurs boutiques", DesignSystem.TEAL));
                    metrics.add(new Metric("Paiement", "Mode test", "Aucun débit réel", DesignSystem.BLUE));
                } else if (utilisateur.getRole() == Role.VENDEUR) {
                    List<String> rows = tableaux.vendeur(utilisateur);
                    int commands = countAfterHeader(rows, "SOUS-COMMANDES À TRAITER");
                    int stockAlerts = countAfterHeader(rows, "OFFRES SOUS LE SEUIL D'ALERTE");
                    String brut = valueAfterPrefix(rows, "Ventes brutes :");
                    String commission = valueAfterPrefix(rows, "Commissions :");
                    String net = valueAfterPrefix(rows, "Net vendeur :");
                    metrics.add(new Metric("Sous-commandes à traiter", String.valueOf(commands), "À préparer ou expédier", DesignSystem.BLUE));
                    metrics.add(new Metric("Alertes de stock", String.valueOf(stockAlerts), "Offres sous le seuil", DesignSystem.ORANGE));
                    metrics.add(new Metric("Ventes brutes du mois", safe(brut), "Activité de la boutique", DesignSystem.TEAL));
                    metrics.add(new Metric("Net vendeur", safe(net), "Après commissions", DesignSystem.PURPLE));
                } else {
                    List<String> cart = panier.consulter(utilisateur);
                    List<String> orders = commandes.mesCommandes(utilisateur);
                    metrics.add(new Metric("Articles dans le panier", String.valueOf(cart.size()), "Avant validation", DesignSystem.TEAL));
                    metrics.add(new Metric("Commandes", String.valueOf(orders.size()), "Historique personnel", DesignSystem.BLUE));
                    metrics.add(new Metric("Mode de paiement", "Test", "Simulation locale", DesignSystem.PURPLE));
                    metrics.add(new Metric("Livraison", "Par boutique", "Suivi par colis", DesignSystem.ORANGE));
                }
            } catch (Exception ex) {
                metrics.clear();
                metrics.add(new Metric("Connexion", "Indisponible", "Vérifiez MySQL et config.properties", DesignSystem.RED));
                metrics.add(new Metric("Interface", "Prête", "Les données nécessitent MySQL", DesignSystem.BLUE));
                metrics.add(new Metric("Paiement", "Mode test", "Aucun débit réel", DesignSystem.PURPLE));
                metrics.add(new Metric("Rôle", roleLabel(utilisateur.getRole()), "Espace personnalisé", DesignSystem.TEAL));
            }
            for (Metric metric : metrics) cards.add(metricCard(metric));
            cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 142));
            cards.setPreferredSize(new Dimension(1000, 142));
            return cards;
        }

        private JPanel metricCard(Metric metric) {
            JPanel card = DesignSystem.surface(15);
            card.setLayout(new BorderLayout(8, 8));
            card.setBorder(new EmptyBorder(16, 17, 15, 17));
            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            JLabel dot = DesignSystem.label("●", 18, true, metric.accent);
            top.add(dot, BorderLayout.WEST);
            top.add(DesignSystem.label("APERÇU", 9, true, DesignSystem.MUTED), BorderLayout.EAST);
            card.add(top, BorderLayout.NORTH);
            JPanel centre = vertical(5);
            centre.add(DesignSystem.label(metric.value, 21, true, DesignSystem.TEXT));
            centre.add(DesignSystem.label(metric.title, 12, true, DesignSystem.TEXT));
            centre.add(DesignSystem.label(metric.helper, 10, false, DesignSystem.MUTED));
            card.add(centre, BorderLayout.CENTER);
            return card;
        }

        private JPanel buildOperationalSummary() {
            JPanel panel = new JPanel(new GridLayout(1, 2, 14, 0));
            panel.setOpaque(false);
            JPanel flow = paddedSurface();
            JPanel flowHeader = new JPanel(new BorderLayout());
            flowHeader.setOpaque(false);
            flowHeader.add(DesignSystem.label("Cycle d'une commande", 15, true, DesignSystem.TEXT), BorderLayout.WEST);
            flowHeader.add(DesignSystem.label("PARCOURS MÉTIER", 9, true, DesignSystem.MUTED), BorderLayout.EAST);
            flow.add(flowHeader, BorderLayout.NORTH);
            JPanel steps = new JPanel(new GridLayout(1, 5, 5, 0));
            steps.setOpaque(false);
            String[] labels = {"Panier", "Commande", "Paiement", "Préparation", "Livraison"};
            String[] nums = {"01", "02", "03", "04", "05"};
            for (int i = 0; i < labels.length; i++) {
                JPanel step = DesignSystem.tinted(i == 0 ? new Color(232, 248, 244) : new Color(244, 247, 251), 10);
                step.setLayout(new BorderLayout(0, 5));
                step.setBorder(new EmptyBorder(10, 6, 10, 6));
                JLabel n = DesignSystem.label(nums[i], 10, true, i == 0 ? DesignSystem.TEAL_DARK : DesignSystem.MUTED);
                n.setHorizontalAlignment(SwingConstants.CENTER);
                JLabel t = DesignSystem.label(labels[i], 10, true, DesignSystem.TEXT);
                t.setHorizontalAlignment(SwingConstants.CENTER);
                step.add(n, BorderLayout.NORTH);
                step.add(t, BorderLayout.CENTER);
                steps.add(step);
            }
            flow.add(steps, BorderLayout.CENTER);

            JPanel info = paddedSurface();
            info.add(DesignSystem.label(attentionTitle(), 15, true, DesignSystem.TEXT), BorderLayout.NORTH);
            JPanel infoBody = vertical(6);
            try {
                List<String> attention = dashboardAttentionRows();
                int shown = 0;
                for (String item : attention) {
                    if (item == null || item.isBlank() || isSectionHeading(item)) continue;
                    infoBody.add(dataRow(item, ++shown));
                    if (shown >= 3) break;
                }
                if (shown == 0) infoBody.add(DesignSystem.muted("Aucun élément à traiter pour le moment."));
            } catch (Exception ex) {
                infoBody.add(DesignSystem.muted("Les données seront visibles dès que MySQL sera disponible."));
            }
            info.add(infoBody, BorderLayout.CENTER);
            panel.add(flow);
            panel.add(info);
            panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 184));
            panel.setPreferredSize(new Dimension(1000, 184));
            return panel;
        }

        private String attentionTitle() {
            return switch (utilisateur.getRole()) {
                case ADMIN -> "Boutiques à examiner";
                case VENDEUR -> "Sous-commandes à traiter";
                case CLIENT -> "Vos dernières commandes";
            };
        }

        private List<String> dashboardAttentionRows() throws Exception {
            if (utilisateur.getRole() == Role.ADMIN) return boutiques.boutiquesEnAttente(utilisateur);
            if (utilisateur.getRole() == Role.CLIENT) return commandes.mesCommandes(utilisateur);
            List<String> rows = tableaux.vendeur(utilisateur);
            List<String> selected = new ArrayList<>();
            String section = "";
            for (String row : rows) {
                if (row.equals("SOUS-COMMANDES À TRAITER")) { section = "orders"; continue; }
                if (row.equals("OFFRES SOUS LE SEUIL D'ALERTE")) { section = "stock"; continue; }
                if (row.isBlank()) { if ("orders".equals(section)) break; continue; }
                if ("orders".equals(section) || "stock".equals(section)) {
                    selected.add(row);
                    if (selected.size() == 3) break;
                }
            }
            return selected;
        }

        private String roleInfoTitle() {
            return switch (utilisateur.getRole()) {
                case ADMIN -> "Administration de la plateforme";
                case VENDEUR -> "Votre espace vendeur";
                case CLIENT -> "Votre parcours d'achat";
            };
        }

        private List<String> roleInfoLines() {
            return switch (utilisateur.getRole()) {
                case ADMIN -> List.of("Validez les boutiques avant publication des offres.",
                        "Organisez le catalogue et suivez les commissions perçues.");
                case VENDEUR -> List.of("Gérez vos offres et les stocks de votre boutique.",
                        "Préparez chaque sous-commande puis créez son expédition.");
                case CLIENT -> List.of("Ajoutez des offres de plusieurs boutiques au même panier.",
                        "Suivez chaque colis et évaluez les produits livrés.");
            };
        }

        private JPanel buildQuickActions() {
            JPanel panel = vertical(10);
            panel.add(DesignSystem.label("Accès rapides", 16, true, DesignSystem.TEXT));
            JPanel row = new JPanel(new GridLayout(1, 3, 12, 0));
            row.setOpaque(false);
            List<NavItem> items = navigationForRole();
            for (int i = 1; i < Math.min(items.size(), 4); i++) {
                NavItem item = items.get(i);
                JButton button = DesignSystem.button(item.icon + "   " + item.title + "  →", DesignSystem.Kind.GHOST);
                button.setHorizontalAlignment(SwingConstants.LEFT);
                button.addActionListener(e -> { item.action.run(); highlightCurrentNav(item.title); });
                row.add(button);
            }
            while (row.getComponentCount() < 3) row.add(new JPanel() {{ setOpaque(false); }});
            panel.add(row);
            panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));
            panel.setPreferredSize(new Dimension(1000, 84));
            return panel;
        }

        private void showContent(JPanel page) {
            pageHost.removeAll();
            JScrollPane scroll = new JScrollPane(page);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getViewport().setBackground(DesignSystem.BACKGROUND);
            scroll.getVerticalScrollBar().setUnitIncrement(18);
            pageHost.add(scroll, "active");
            pageLayout.show(pageHost, "active");
            pageHost.revalidate();
            pageHost.repaint();
        }

        private void openModule(Module module) {
            setTopTitle(module.title, module.subtitle);
            JPanel page = vertical(18);
            page.setBorder(new EmptyBorder(24, 30, 30, 30));
            JPanel heading = horizontal(10);
            heading.add(DesignSystem.label(module.icon, 24, true, DesignSystem.TEAL_DARK));
            heading.add(DesignSystem.label(module.title, 20, true, DesignSystem.TEXT));
            heading.setAlignmentX(Component.LEFT_ALIGNMENT);
            heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
            page.add(heading);
            JLabel subtitle = DesignSystem.muted(module.subtitle);
            subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
            page.add(subtitle);

            JPanel actionSection = vertical(9);
            actionSection.setAlignmentX(Component.LEFT_ALIGNMENT);
            actionSection.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
            actionSection.add(DesignSystem.label("ACTIONS", 10, true, DesignSystem.MUTED));
            JPanel actionRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
            actionRow.setOpaque(false);
            for (UiAction item : module.actions) {
                JButton button = DesignSystem.button(item.label, item.primary ? DesignSystem.Kind.PRIMARY : DesignSystem.Kind.GHOST);
                button.addActionListener(e -> executer(item.action));
                actionRow.add(button);
            }
            JButton refresh = DesignSystem.button("↻ Actualiser", DesignSystem.Kind.GHOST);
            refresh.addActionListener(e -> actualiserListe());
            actionRow.add(refresh);
            actionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
            actionSection.add(actionRow);
            page.add(actionSection);

            JPanel dataCard = DesignSystem.surface(16);
            dataCard.setAlignmentX(Component.LEFT_ALIGNMENT);
            dataCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            dataCard.setLayout(new BorderLayout(12, 14));
            dataCard.setBorder(new EmptyBorder(18, 20, 18, 20));
            JPanel dataHeader = new JPanel(new BorderLayout());
            dataHeader.setOpaque(false);
            dataHeader.add(DesignSystem.label(module.dataTitle, 15, true, DesignSystem.TEXT), BorderLayout.WEST);
            dataHeader.add(DesignSystem.label("DONNÉES DE LA PLATEFORME", 9, true, DesignSystem.MUTED), BorderLayout.EAST);
            dataCard.add(dataHeader, BorderLayout.NORTH);
            currentRows = vertical(8);
            JScrollPane rowsScroll = new JScrollPane(currentRows);
            rowsScroll.setBorder(BorderFactory.createEmptyBorder());
            rowsScroll.getViewport().setBackground(DesignSystem.SURFACE);
            rowsScroll.getVerticalScrollBar().setUnitIncrement(16);
            dataCard.add(rowsScroll, BorderLayout.CENTER);
            page.add(dataCard);
            currentLoader = module.loader;
            showContent(page);
            actualiserListe();
            highlightCurrentNav(module.title);
        }

        private void actualiserListe() {
            if (currentLoader == null) return;
            try {
                afficherListe(currentLoader.load());
            } catch (Exception ex) {
                renderRows(currentRows, List.of(), "Impossible de charger ces données. " + safe(ex.getMessage()));
            }
        }

        private void executer(Action action) {
            try {
                action.executer();
                actualiserListe();
            } catch (Exception ex) {
                erreur(this, ex);
            }
        }

        private void afficherListe(List<String> lines) {
            renderRows(currentRows, lines, "Aucune donnée à afficher pour le moment.");
        }

        private void renderRows(JPanel target, List<String> lines, String emptyMessage) {
            if (target == null) return;
            target.removeAll();
            if (lines == null || lines.isEmpty()) {
                JPanel empty = DesignSystem.tinted(new Color(247, 249, 252), 12);
                empty.setLayout(new BorderLayout());
                empty.setBorder(new EmptyBorder(18, 18, 18, 18));
                empty.setPreferredSize(new Dimension(1000, 60));
                empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
                empty.add(DesignSystem.muted(emptyMessage), BorderLayout.CENTER);
                target.add(empty);
            } else {
                int index = 0;
                for (String line : lines) {
                    if (line == null || line.isBlank()) continue;
                    String trimmed = line.trim();
                    if (isSectionHeading(trimmed)) {
                        JLabel heading = DesignSystem.label(trimmed.replace(":", ""), 10, true, DesignSystem.TEAL_DARK);
                        heading.setBorder(new EmptyBorder(12, 4, 3, 0));
                        target.add(heading);
                    } else {
                        target.add(dataRow(trimmed, ++index));
                    }
                }
                if (target.getComponentCount() == 0) {
                    target.add(DesignSystem.muted(emptyMessage));
                }
            }
            target.revalidate();
            target.repaint();
        }

        private JPanel dataRow(String text, int index) {
            JPanel row = DesignSystem.surface(11);
            row.setLayout(new BorderLayout(12, 0));
            row.setBorder(new EmptyBorder(10, 12, 10, 13));
            JPanel marker = DesignSystem.tinted(new Color(235, 247, 244), 8);
            marker.setPreferredSize(new Dimension(34, 34));
            marker.setLayout(new BorderLayout());
            JLabel number = DesignSystem.label(String.format(Locale.ROOT, "%02d", index), 10, true, DesignSystem.TEAL_DARK);
            number.setHorizontalAlignment(SwingConstants.CENTER);
            marker.add(number);
            row.add(marker, BorderLayout.WEST);

            String[] parts = text.split("\\s+\\|\\s+", 2);
            JPanel content = vertical(3);
            content.add(DesignSystem.label(parts[0], 13, true, DesignSystem.TEXT));
            if (parts.length > 1) {
                JTextArea detail = new JTextArea(parts[1]);
                detail.setFont(DesignSystem.SMALL);
                detail.setForeground(DesignSystem.MUTED);
                detail.setLineWrap(true);
                detail.setWrapStyleWord(true);
                detail.setEditable(false);
                detail.setOpaque(false);
                detail.setBorder(null);
                detail.setAlignmentX(Component.LEFT_ALIGNMENT);
                content.add(detail);
            }
            content.setAlignmentY(Component.CENTER_ALIGNMENT);
            row.add(content, BorderLayout.CENTER);
            row.setPreferredSize(new Dimension(1000, 62));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
            String status = statusIn(text);
            if (status != null) {
                JLabel badge = statusBadge(status);
                row.add(badge, BorderLayout.EAST);
            }
            return row;
        }

        private JLabel statusBadge(String status) {
            Color bg;
            Color fg;
            String normalized = status.toUpperCase(Locale.ROOT);
            if (normalized.contains("VALID") || normalized.contains("PAYE") || normalized.contains("LIVR")) {
                bg = new Color(229, 247, 239); fg = new Color(22, 133, 91);
            } else if (normalized.contains("ATTENTE") || normalized.contains("PREPARATION") || normalized.contains("TRANSIT")) {
                bg = new Color(255, 245, 224); fg = new Color(174, 105, 26);
            } else if (normalized.contains("ANNU") || normalized.contains("REFUS") || normalized.contains("SUSPEND")) {
                bg = new Color(255, 236, 237); fg = DesignSystem.RED;
            } else {
                bg = new Color(235, 241, 250); fg = DesignSystem.BLUE;
            }
            JLabel label = DesignSystem.label(status, 10, true, fg);
            label.setOpaque(true);
            label.setBackground(bg);
            label.setBorder(new EmptyBorder(6, 9, 6, 9));
            return label;
        }

        private boolean isSectionHeading(String text) {
            return text.endsWith(":") || text.equals(text.toUpperCase(Locale.ROOT)
                    ) && text.length() > 4 && !text.contains("|");
        }

        private String statusIn(String line) {
            String[] statuses = {"EN_ATTENTE", "VALIDEE", "SUSPENDUE", "PAYEE", "EN_PREPARATION",
                    "EXPEDIEE", "EN_TRANSIT", "LIVREE", "ANNULEE", "EXPIREE", "REMBOURSEE", "NEUF", "OCCASION"};
            String upper = line.toUpperCase(Locale.ROOT);
            for (String status : statuses) {
                if (upper.contains(status)) {
                    return switch (status) {
                        case "EN_ATTENTE" -> "À traiter";
                        case "VALIDEE" -> "Validée";
                        case "SUSPENDUE" -> "Suspendue";
                        case "PAYEE" -> "Payée";
                        case "EN_PREPARATION" -> "En préparation";
                        case "EXPEDIEE" -> "Expédiée";
                        case "EN_TRANSIT" -> "En transit";
                        case "LIVREE" -> "Livrée";
                        case "ANNULEE" -> "Annulée";
                        case "EXPIREE" -> "Expirée";
                        case "REMBOURSEE" -> "Remboursée";
                        case "NEUF" -> "Neuf";
                        case "OCCASION" -> "Occasion";
                        default -> status;
                    };
                }
            }
            return null;
        }

        private Module clientCatalogue() {
            return new Module("Catalogue", "Explorez les produits et comparez les offres des boutiques validées.", "◇",
                    "Offres disponibles", () -> panier.offresDisponibles(utilisateur),
                    new UiAction("⌕  Rechercher", false, this::rechercherOffres),
                    new UiAction("Filtrer le catalogue", false, this::rechercherOffres),
                    new UiAction("Voir les facettes", false, () -> afficherListe(recherche.facettes(utilisateur))),
                    new UiAction("＋ Ajouter au panier", true, () -> ajouterAuPanier()));
        }

        private Module clientPanier() {
            return new Module("Mon panier", "Regroupez dans un même panier les offres de plusieurs boutiques.", "▱",
                    "Contenu du panier", () -> panier.consulter(utilisateur),
                    new UiAction("＋ Ajouter une offre", true, this::ajouterAuPanier),
                    new UiAction("Modifier une quantité", false, this::modifierQuantite),
                    new UiAction("Retirer une offre", false, this::retirerOffre),
                    new UiAction("Ajouter une adresse", false, this::ajouterAdresse),
                    new UiAction("Valider le panier", true, this::creerCommande));
        }

        private Module clientCommandes() {
            return new Module("Mes commandes", "Consultez vos commandes et gérez leur paiement ou leur annulation.", "▤",
                    "Historique des commandes", () -> commandes.mesCommandes(utilisateur),
                    new UiAction("Payer une commande", true, this::payerCommande),
                    new UiAction("Annuler une commande", false, this::annulerCommande),
                    new UiAction("Demander un remboursement", false, this::rembourserCommande),
                    new UiAction("Voir le détail / facture", false, this::voirDetailsCommande),
                    new UiAction("Imprimer une facture", false, this::imprimerDocument));
        }

        private Module clientLivraison() {
            return new Module("Livraison & avis", "Suivez vos colis boutique par boutique et évaluez les produits reçus.", "↗",
                    "Articles pouvant recevoir un avis", () -> avis.mesArticlesACommenter(utilisateur),
                    new UiAction("Suivre une commande", true, this::suivreCommande),
                    new UiAction("Laisser un avis", false, this::deposerAvis),
                    new UiAction("Consulter les avis d'un produit", false, this::voirAvis));
        }

        private Module clientBoutique() {
            return new Module("Ma boutique", "Vous êtes client ? Demandez l'ouverture de votre propre boutique.", "⌂",
                    "État des demandes", () -> List.of("Une demande d'ouverture peut être soumise depuis cet espace.",
                            "La boutique doit être validée par l'administrateur avant de publier des offres."),
                    new UiAction("Demander l'ouverture d'une boutique", true, this::demanderOuvertureBoutique));
        }

        private Module clientDocuments() {
            return new Module("Documents", "Préparez et imprimez vos documents commerciaux.", "▧",
                    "Commandes pouvant être facturées", () -> commandes.mesCommandes(utilisateur),
                    new UiAction("Aperçu et impression de facture", true, this::imprimerDocument));
        }

        private Module vendeurOffres() {
            return new Module("Mes offres", "Publiez vos offres, fixez les prix et maîtrisez les stocks de votre boutique.", "◇",
                    "Offres de votre boutique", () -> offres.mesOffres(utilisateur),
                    new UiAction("＋ Publier une offre", true, this::publierOffre),
                    new UiAction("Ajuster le stock", false, this::ajusterStock),
                    new UiAction("Désactiver une offre", false, () -> changerEtatOffre(false)),
                    new UiAction("Réactiver une offre", false, () -> changerEtatOffre(true)));
        }

        private Module vendeurCommandes() {
            return new Module("Sous-commandes", "Chaque boutique traite uniquement la part qui lui est attribuée.", "▤",
                    "Sous-commandes de votre boutique", () -> commandes.commandesDeMaBoutique(utilisateur),
                    new UiAction("Voir le détail", false, this::voirDetailsSousCommande),
                    new UiAction("Créer une expédition", true, this::creerExpedition),
                    new UiAction("Imprimer le bon de préparation", false, this::imprimerDocument));
        }

        private Module vendeurExpeditions() {
            return new Module("Expéditions & suivi", "Créez les expéditions et mettez à jour les événements de suivi.", "↗",
                    "Sous-commandes à expédier", () -> commandes.commandesDeMaBoutique(utilisateur),
                    new UiAction("＋ Créer une expédition", true, this::creerExpedition),
                    new UiAction("Mettre à jour le suivi", false, this::mettreAJourSuivi),
                    new UiAction("Imprimer une étiquette", false, this::imprimerDocument));
        }

        private Module vendeurReleve() {
            return new Module("Relevé vendeur", "Consultez vos ventes brutes, les commissions et le montant net à reverser.", "▥",
                    "Synthèse de l'activité", () -> tableaux.vendeur(utilisateur),
                    new UiAction("Générer un relevé par période", true, this::imprimerDocument));
        }

        private Module adminBoutiques() {
            return new Module("Boutiques", "Examinez les demandes d'ouverture et gérez les statuts des boutiques.", "⌂",
                    "Demandes en attente", () -> boutiques.boutiquesEnAttente(utilisateur),
                    new UiAction("Valider une boutique", true, () -> changerStatutBoutique(StatutBoutique.VALIDEE)),
                    new UiAction("Suspendre une boutique", false, () -> changerStatutBoutique(StatutBoutique.SUSPENDUE)));
        }

        private Module adminCatalogue() {
            return new Module("Catalogue", "Créez les fiches produit communes aux offres des vendeurs.", "◇",
                    "Produits du catalogue", () -> catalogue.produits(utilisateur),
                    new UiAction("＋ Créer un produit", true, this::creerProduit),
                    new UiAction("Voir les catégories", false, () -> afficherListe(catalogue.categories(utilisateur))),
                    new UiAction("Créer une catégorie", false, this::creerCategorie));
        }

        private Module adminCategories() {
            return new Module("Catégories", "Structurez le catalogue à l'aide de catégories et de sous-catégories.", "▦",
                    "Arborescence des catégories", () -> catalogue.categories(utilisateur),
                    new UiAction("＋ Créer une catégorie", true, this::creerCategorie),
                    new UiAction("Voir les produits", false, () -> afficherListe(catalogue.produits(utilisateur))));
        }

        private void ajouterAuPanier() throws Exception {
            afficherListe(panier.offresDisponibles(utilisateur));
            Long idOffre = demanderId(this, "Identifiant de l'offre à ajouter");
            Integer quantity = demanderNombre(this, "Quantité souhaitée");
            if (idOffre != null && quantity != null) {
                panier.ajouter(utilisateur, idOffre, quantity);
                message(this, "Offre ajoutée au panier.");
            }
        }

        private void modifierQuantite() throws Exception {
            afficherListe(panier.consulter(utilisateur));
            Long id = demanderId(this, "Identifiant de l'offre dans le panier");
            Integer quantity = demanderNombre(this, "Nouvelle quantité (0 pour retirer)");
            if (id != null && quantity != null) panier.modifier(utilisateur, id, quantity);
        }

        private void retirerOffre() throws Exception {
            afficherListe(panier.consulter(utilisateur));
            Long id = demanderId(this, "Identifiant de l'offre à retirer");
            if (id != null) panier.retirer(utilisateur, id);
        }

        private void rechercherOffres() throws Exception {
            String keyword = demanderTexte(this, "Nom ou description du produit");
            String category = demanderTexte(this, "Identifiant de catégorie (facultatif)");
            String min = demanderTexte(this, "Prix minimum en FCFA (facultatif)");
            String max = demanderTexte(this, "Prix maximum en FCFA (facultatif)");
            String state = demanderTexte(this, "État : NEUF ou OCCASION (facultatif)");
            String maker = demanderTexte(this, "Marque (facultatif)");
            Long idCategory = category == null || category.isBlank() ? null : Long.valueOf(category);
            BigDecimal minimum = min == null || min.isBlank() ? null : new BigDecimal(min.replace(',', '.'));
            BigDecimal maximum = max == null || max.isBlank() ? null : new BigDecimal(max.replace(',', '.'));
            afficherListe(recherche.rechercher(utilisateur, keyword, idCategory, minimum, maximum, state, maker));
        }

        private void ajouterAdresse() throws Exception {
            JTextField street = DesignSystem.field(24);
            JTextField city = DesignSystem.field(24);
            JPanel fields = new JPanel(new GridLayout(2, 1, 0, 10));
            fields.setBackground(Color.WHITE);
            fields.add(formField("Rue et numéro", street));
            fields.add(formField("Ville", city));
            int choice = JOptionPane.showConfirmDialog(this, fields, "Nouvelle adresse de livraison",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            long id = commandes.ajouterAdresse(utilisateur, street.getText().trim(), city.getText().trim());
            message(this, "Adresse enregistrée sous le numéro " + id + ".");
            afficherListe(commandes.mesAdresses(utilisateur));
        }

        private void creerCommande() throws Exception {
            afficherListe(commandes.mesAdresses(utilisateur));
            Long addressId = demanderId(this, "Identifiant de l'adresse de livraison");
            if (addressId == null) return;
            long id = commandes.creerCommande(utilisateur, addressId);
            message(this, "Commande n° " + id + " créée. Le paiement doit être effectué dans les 15 minutes.");
            afficherListe(commandes.mesCommandes(utilisateur));
        }

        private void annulerCommande() throws Exception {
            afficherListe(commandes.mesCommandes(utilisateur));
            Long id = demanderId(this, "Numéro de la commande à annuler");
            if (id == null) return;
            int confirm = JOptionPane.showConfirmDialog(this, "Confirmer l'annulation de la commande n° " + id + " ?",
                    "Confirmation", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                commandes.annuler(utilisateur, id);
                message(this, "Commande annulée. Le stock réservé a été libéré.");
            }
        }

        private void payerCommande() throws Exception {
            afficherListe(commandes.mesCommandes(utilisateur));
            Long id = demanderId(this, "Numéro de la commande à payer");
            if (id == null) return;
            Object[] options = {"Paiement accepté (test)", "Paiement refusé (test)", "Retour"};
            int choice = JOptionPane.showOptionDialog(this, "Résultat du paiement simulé",
                    "Paiement en mode test", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, options, options[0]);
            if (choice == 0 || choice == 1) {
                paiements.payer(utilisateur, id, choice == 0);
                message(this, choice == 0 ? "Paiement de test accepté." : "Paiement de test refusé.");
            }
        }

        private void rembourserCommande() throws Exception {
            afficherListe(commandes.mesCommandes(utilisateur));
            Long id = demanderId(this, "Numéro de la commande à rembourser");
            if (id == null) return;
            int confirm = JOptionPane.showConfirmDialog(this, "Effectuer le remboursement simulé de la commande n° " + id + " ?",
                    "Confirmer le remboursement", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                long refund = paiements.rembourser(utilisateur, id);
                message(this, "Remboursement de test enregistré. Référence : " + refund);
            }
        }

        private void voirDetailsCommande() throws Exception {
            afficherListe(commandes.mesCommandes(utilisateur));
            Long id = demanderId(this, "Numéro de la commande à consulter");
            if (id != null) afficherListe(commandes.detailsCommande(utilisateur, id));
        }

        private void suivreCommande() throws Exception {
            afficherListe(commandes.mesCommandes(utilisateur));
            Long id = demanderId(this, "Numéro de la commande à suivre");
            if (id != null) afficherListe(expeditions.suiviClient(utilisateur, id));
        }

        private void deposerAvis() throws Exception {
            afficherListe(avis.mesArticlesACommenter(utilisateur));
            Long lineId = demanderId(this, "Numéro de la ligne livrée à noter");
            Integer rating = demanderNombre(this, "Note de 1 à 5");
            if (lineId == null || rating == null) return;
            String comment = demanderTexte(this, "Commentaire (facultatif)");
            long id = avis.deposer(utilisateur, lineId, rating, comment == null ? "" : comment);
            message(this, "Avis enregistré sous le numéro " + id + ".");
        }

        private void voirAvis() throws Exception {
            Long productId = demanderId(this, "Identifiant du produit");
            if (productId != null) afficherListe(avis.voirAvis(utilisateur, productId));
        }

        private void demanderOuvertureBoutique() throws Exception {
            JTextField name = DesignSystem.field(24);
            JTextArea description = new JTextArea(3, 24);
            description.setFont(DesignSystem.BODY);
            description.setLineWrap(true);
            description.setWrapStyleWord(true);
            JTextField payout = DesignSystem.field(24);
            JPanel form = new JPanel(new GridLayout(3, 1, 0, 10));
            form.setBackground(Color.WHITE);
            form.add(formField("Nom de la boutique", name));
            form.add(formField("Description", new JScrollPane(description)));
            form.add(formField("Coordonnées de reversement", payout));
            int choice = JOptionPane.showConfirmDialog(this, form, "Demande d'ouverture de boutique",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            Boutique boutique = new Boutique();
            boutique.setNom(name.getText().trim());
            boutique.setDescription(description.getText().trim());
            boutique.setCoordonneesReversement(payout.getText().trim());
            long id = boutiques.demanderOuverture(utilisateur, boutique);
            message(this, "Demande envoyée. Référence : " + id);
        }

        private void ajusterStock() throws Exception {
            afficherListe(offres.mesOffres(utilisateur));
            Long id = demanderId(this, "Identifiant de l'offre");
            Integer stock = demanderNombre(this, "Nouveau stock physique");
            if (id != null && stock != null) offres.ajusterStock(utilisateur, id, stock);
        }

        private void publierOffre() throws Exception {
            long shopId = offres.maBoutique(utilisateur);
            if (shopId < 1) throw new IllegalStateException("Aucune boutique n'est associée à ce compte.");
            JTextField productId = DesignSystem.field(18);
            JTextField price = DesignSystem.field(18);
            JTextField stock = DesignSystem.field(18);
            JTextField alert = DesignSystem.field(18);
            JComboBox<Etat> state = new JComboBox<>(Etat.values());
            JPanel form = new JPanel(new GridLayout(5, 1, 0, 9));
            form.setBackground(Color.WHITE);
            form.add(formField("ID de la fiche produit", productId));
            form.add(formField("Prix en FCFA", price));
            form.add(formField("Stock physique", stock));
            form.add(formField("Seuil d'alerte", alert));
            form.add(formField("État de l'offre", state));
            int choice = JOptionPane.showConfirmDialog(this, form, "Publier une offre",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            Offre offer = new Offre();
            offer.setIdBoutique(shopId);
            offer.setIdProduit(Long.parseLong(productId.getText().trim()));
            offer.setPrix(new BigDecimal(price.getText().trim().replace(',', '.')));
            offer.setStockPhysique(Integer.parseInt(stock.getText().trim()));
            offer.setSeuilAlerte(Integer.parseInt(alert.getText().trim()));
            offer.setEtat((Etat) state.getSelectedItem());
            long id = offres.publier(utilisateur, offer);
            message(this, "Offre publiée. Référence : " + id);
        }

        private void changerEtatOffre(boolean active) throws Exception {
            afficherListe(offres.mesOffres(utilisateur));
            Long id = demanderId(this, "Identifiant de l'offre");
            if (id != null) offres.activer(utilisateur, id, active);
        }

        private void voirDetailsSousCommande() throws Exception {
            afficherListe(commandes.commandesDeMaBoutique(utilisateur));
            Long id = demanderId(this, "Numéro de la sous-commande");
            if (id != null) afficherListe(commandes.detailsSousCommande(utilisateur, id));
        }

        private void creerExpedition() throws Exception {
            afficherListe(commandes.commandesDeMaBoutique(utilisateur));
            Long id = demanderId(this, "Numéro de la sous-commande payée");
            if (id == null) return;
            String carrier = demanderTexte(this, "Nom du transporteur");
            String tracking = demanderTexte(this, "Numéro de suivi");
            if (carrier == null || tracking == null) return;
            long shipment = expeditions.creerExpedition(utilisateur, id, carrier, tracking);
            message(this, "Expédition créée. Référence : " + shipment);
        }

        private void mettreAJourSuivi() throws Exception {
            afficherListe(commandes.commandesDeMaBoutique(utilisateur));
            Long id = demanderId(this, "Numéro de la sous-commande");
            if (id == null) return;
            TypeEvenement[] events = {TypeEvenement.EXPEDIEE, TypeEvenement.EN_TRANSIT, TypeEvenement.LIVREE};
            TypeEvenement next = (TypeEvenement) JOptionPane.showInputDialog(this, "Nouvel événement de suivi",
                    "Suivi d'expédition", JOptionPane.QUESTION_MESSAGE, null, events, events[0]);
            if (next != null) expeditions.mettreAJourSuivi(utilisateur, id, next);
        }

        private void changerStatutBoutique(StatutBoutique status) throws Exception {
            afficherListe(boutiques.boutiquesEnAttente(utilisateur));
            Long id = demanderId(this, "Identifiant de la boutique");
            if (id == null) return;
            String verb = status == StatutBoutique.VALIDEE ? "valider" : "suspendre";
            int confirm = JOptionPane.showConfirmDialog(this, "Confirmer l'action : " + verb + " la boutique n° " + id + " ?",
                    "Confirmation", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) boutiques.validerOuSuspendre(utilisateur, id, status);
        }

        private void creerCategorie() throws Exception {
            JTextField name = DesignSystem.field(22);
            JTextField parentId = DesignSystem.field(22);
            JPanel form = new JPanel(new GridLayout(2, 1, 0, 10));
            form.setBackground(Color.WHITE);
            form.add(formField("Nom de la catégorie", name));
            form.add(formField("ID de la catégorie parente (facultatif)", parentId));
            int choice = JOptionPane.showConfirmDialog(this, form, "Créer une catégorie",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            Categorie category = new Categorie();
            category.setNom(name.getText().trim());
            if (!parentId.getText().isBlank()) {
                Categorie parent = new Categorie();
                parent.setId(Long.parseLong(parentId.getText().trim()));
                category.setParent(parent);
            }
            long id = catalogue.creerCategorie(utilisateur, category);
            message(this, "Catégorie créée. Référence : " + id);
        }

        private void creerProduit() throws Exception {
            JTextField name = DesignSystem.field(22);
            JTextArea description = new JTextArea(3, 22);
            description.setFont(DesignSystem.BODY);
            description.setLineWrap(true);
            description.setWrapStyleWord(true);
            JTextField brand = DesignSystem.field(22);
            JTextField category = DesignSystem.field(22);
            JPanel form = new JPanel(new GridLayout(4, 1, 0, 9));
            form.setBackground(Color.WHITE);
            form.add(formField("Nom du produit", name));
            form.add(formField("Description", new JScrollPane(description)));
            form.add(formField("Marque", brand));
            form.add(formField("Identifiant de catégorie", category));
            int choice = JOptionPane.showConfirmDialog(this, form, "Créer une fiche produit",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            Produit product = new Produit();
            product.setNom(name.getText().trim());
            product.setDescription(description.getText().trim());
            product.setMarque(brand.getText().trim());
            product.setIdCategorie(Long.parseLong(category.getText().trim()));
            long id = catalogue.creerProduit(utilisateur, product);
            message(this, "Fiche produit créée. Référence : " + id);
        }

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
                String[] options = {"Bon de préparation", "Étiquette d'expédition", "Relevé vendeur"};
                type = (String) JOptionPane.showInputDialog(this, "Choisissez le document à produire",
                        "Documents", JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
                if (type == null) return;
                if ("Relevé vendeur".equals(type)) {
                    String start = demanderTexte(this, "Date de début (AAAA-MM-JJ)");
                    String end = demanderTexte(this, "Date de fin (AAAA-MM-JJ)");
                    if (start == null || end == null) return;
                    details = tableaux.releve(utilisateur, LocalDate.parse(start), LocalDate.parse(end));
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

            StringBuilder text = new StringBuilder("PLACE DE MARCHÉ MULTI-VENDEURS\n");
            text.append(type).append("\nDate : ").append(LocalDate.now())
                    .append("\nÉmis pour : ").append(utilisateur.getNom()).append("\n\n");
            for (String line : details) text.append(line).append('\n');
            JTextArea preview = new JTextArea(text.toString(), 22, 60);
            preview.setEditable(false);
            preview.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            int choice = JOptionPane.showConfirmDialog(this, new JScrollPane(preview),
                    "Aperçu avant impression", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;
            try { preview.print(); }
            catch (PrinterException ex) { throw new IllegalStateException("Erreur d'impression : " + ex.getMessage(), ex); }
        }

        private static int countAfterHeader(List<String> rows, String header) {
            boolean active = false;
            int count = 0;
            for (String row : rows) {
                if (row.equalsIgnoreCase(header)) { active = true; continue; }
                if (active && row.isBlank()) break;
                if (active) count++;
            }
            return count;
        }

        private static String valueAfterPrefix(List<String> rows, String prefix) {
            for (String row : rows) if (row.startsWith(prefix)) return row.substring(prefix.length()).trim();
            return "—";
        }
    }

    private interface Action { void executer() throws Exception; }
    private interface DataLoader { List<String> load() throws Exception; }

    private static final class Metric {
        final String title, value, helper;
        final Color accent;
        Metric(String title, String value, String helper, Color accent) {
            this.title = title; this.value = value; this.helper = helper; this.accent = accent;
        }
    }

    private static final class UiAction {
        final String label;
        final boolean primary;
        final Action action;
        UiAction(String label, boolean primary, Action action) {
            this.label = label; this.primary = primary; this.action = action;
        }
    }

    private static final class Module {
        final String title, subtitle, icon, dataTitle;
        final DataLoader loader;
        final List<UiAction> actions;
        Module(String title, String subtitle, String icon, String dataTitle,
                DataLoader loader, UiAction... actions) {
            this.title = title; this.subtitle = subtitle; this.icon = icon; this.dataTitle = dataTitle;
            this.loader = loader; this.actions = List.of(actions);
        }
    }

    private static final class NavItem {
        final String title, icon;
        final Runnable action;
        NavItem(String title, String icon, Runnable action) {
            this.title = title; this.icon = icon; this.action = action;
        }
    }

    private static String roleLabel(Role role) {
        return switch (role) {
            case ADMIN -> "Administrateur";
            case VENDEUR -> "Vendeur";
            case CLIENT -> "Client";
        };
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) return "PM";
        String[] parts = name.trim().split("\\s+");
        return (parts[0].substring(0, 1) + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : ""))
                .toUpperCase(Locale.ROOT);
    }

    private static String firstName(String name) {
        return name == null || name.isBlank() ? "" : name.trim().split("\\s+")[0];
    }

    private static String truncate(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    private static String safe(String text) {
        return text == null || text.isBlank() ? "—" : text;
    }
}
