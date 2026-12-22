package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.JPasswordField;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

/** Palette et composants partagés de l'interface Place de marché. */
final class DesignSystem {
    static final Color NAVY = new Color(14, 29, 54);
    static final Color NAVY_LIGHT = new Color(24, 43, 72);
    static final Color TEAL = new Color(13, 166, 132);
    static final Color TEAL_DARK = new Color(8, 132, 105);
    static final Color BACKGROUND = new Color(245, 247, 250);
    static final Color SURFACE = Color.WHITE;
    static final Color TEXT = new Color(26, 39, 61);
    static final Color MUTED = new Color(111, 124, 145);
    static final Color BORDER = new Color(225, 231, 239);
    static final Color BLUE = new Color(44, 123, 218);
    static final Color ORANGE = new Color(224, 135, 48);
    static final Color PURPLE = new Color(126, 87, 194);
    static final Color RED = new Color(201, 74, 79);
    static final Font BODY = new Font("Segoe UI", Font.PLAIN, 14);
    static final Font BODY_MEDIUM = new Font("Segoe UI", Font.BOLD, 14);
    static final Font SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    static final Font TITLE = new Font("Segoe UI", Font.BOLD, 27);
    static final Font SUBTITLE = new Font("Segoe UI", Font.PLAIN, 14);

    private DesignSystem() {}

    static void apply() {
        UIManager.put("Label.font", BODY);
        UIManager.put("Button.font", BODY_MEDIUM);
        UIManager.put("TextField.font", BODY);
        UIManager.put("PasswordField.font", BODY);
        UIManager.put("OptionPane.messageFont", BODY);
        UIManager.put("OptionPane.buttonFont", BODY_MEDIUM);
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("Button.background", SURFACE);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("TextField.background", SURFACE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", TEXT);
        UIManager.put("TextField.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(8, 10, 8, 10)));
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        return label;
    }

    static JLabel title(String text) {
        return label(text, 25, true, TEXT);
    }

    static JLabel muted(String text) {
        return label(text, 13, false, MUTED);
    }

    static JPanel surface(int radius) {
        return new SurfacePanel(SURFACE, BORDER, radius);
    }

    static JPanel tinted(Color color, int radius) {
        return new SurfacePanel(color, color, radius);
    }

    static JButton button(String text, Kind kind) {
        JButton button = new JButton(text);
        button.setFont(BODY_MEDIUM);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(10, 16, 10, 16));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(kind == Kind.PRIMARY ? TEAL : BORDER),
                new EmptyBorder(3, 8, 3, 8)));
        switch (kind) {
            case PRIMARY -> {
                button.setBackground(TEAL);
                button.setForeground(Color.WHITE);
                button.setOpaque(true);
            }
            case DARK -> {
                button.setBackground(NAVY);
                button.setForeground(Color.WHITE);
                button.setOpaque(true);
            }
            case DANGER -> {
                button.setBackground(new Color(255, 244, 244));
                button.setForeground(RED);
                button.setOpaque(true);
            }
            case GHOST -> {
                button.setBackground(SURFACE);
                button.setForeground(TEXT);
                button.setOpaque(true);
            }
        }
        return button;
    }

    static JTextField field(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(BODY);
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setCaretColor(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(9, 11, 9, 11)));
        return field;
    }

    static JPasswordField passwordField(int columns) {
        JPasswordField field = new JPasswordField(columns);
        field.setFont(BODY);
        field.setForeground(TEXT);
        field.setBackground(SURFACE);
        field.setCaretColor(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(9, 11, 9, 11)));
        return field;
    }

    enum Kind { PRIMARY, DARK, GHOST, DANGER }

    static final class SurfacePanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private final Color fill;
        private final Color stroke;
        private final int radius;

        SurfacePanel(Color fill, Color stroke, int radius) {
            this.fill = fill;
            this.stroke = stroke;
            this.radius = radius;
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (!fill.equals(stroke)) {
                g.setStroke(new BasicStroke(1f));
                g.setColor(stroke);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            } else {
                g.setStroke(new BasicStroke(1f));
                g.setColor(new Color(0, 0, 0, 12));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }
}
