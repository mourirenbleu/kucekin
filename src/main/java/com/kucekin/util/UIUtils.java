package com.kucekin.util;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

/**
 * Centralized visual theme and reusable Swing helpers for Kucek.in.
 * Brand colors are intentionally prominent: Sky Blue for the workspace,
 * Royal Blue for navigation/actions, and Amber for important highlights.
 */
public final class UIUtils {
    // Brand palette supplied for the Kucek.in project.
    public static final Color SKY_BLUE = new Color(0xA9DDF2);
    public static final Color ROYAL_BLUE = new Color(0x477DB8);
    public static final Color AMBER = new Color(0xFFBD59);

    // Supporting shades. White is reserved for small input/readability areas.
    public static final Color NAVY = new Color(0x193B5A);
    public static final Color PRIMARY = ROYAL_BLUE;
    public static final Color PRIMARY_HOVER = new Color(0x35699F);
    public static final Color LIGHT_BLUE = new Color(0xC9EAF8);
    public static final Color CARD_BLUE = new Color(0xD5EFFA);
    public static final Color CARD_ALT = new Color(0xBFE4F5);
    public static final Color INPUT_SURFACE = new Color(0xF3FAFE);
    public static final Color AMBER_SOFT = new Color(0xFFE9C7);
    public static final Color AMBER_TEXT = new Color(0x674000);
    public static final Color BACKGROUND = SKY_BLUE;
    public static final Color SURFACE = CARD_BLUE;
    public static final Color TEXT = new Color(0x183B59);
    public static final Color MUTED = new Color(0x3F6988);
    public static final Color BORDER = new Color(0x78B6D3);
    public static final Color TABLE_GRID = new Color(0xA9D4E8);
    public static final Color SUCCESS = new Color(0x26765C);
    public static final Color DANGER = new Color(0xA83F48);
    public static final Color WHITE = new Color(0xFFFFFF);

    // Backward-compatible aliases used by existing screens.
    public static final Color BLUE = ROYAL_BLUE;

    private static final Font BODY_FONT = new Font("SansSerif", Font.PLAIN, 13);
    private static final Font BUTTON_FONT = new Font("SansSerif", Font.BOLD, 13);

    private UIUtils() {}

    public static void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Swing's default Look & Feel remains usable if the system one fails.
        }

        UIManager.put("Panel.background", SURFACE);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Button.font", BUTTON_FONT);
        UIManager.put("Button.background", PRIMARY);
        UIManager.put("Button.foreground", NAVY);
        UIManager.put("Button.select", PRIMARY_HOVER);
        UIManager.put("Label.font", BODY_FONT);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("TextField.font", BODY_FONT);
        UIManager.put("TextField.background", INPUT_SURFACE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", ROYAL_BLUE);
        UIManager.put("TextField.selectionBackground", SKY_BLUE);
        javax.swing.border.Border inputBorder = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(8, 10, 8, 10));
        UIManager.put("TextField.border", inputBorder);
        UIManager.put("FormattedTextField.border", inputBorder);
        UIManager.put("PasswordField.border", inputBorder);
        UIManager.put("PasswordField.font", BODY_FONT);
        UIManager.put("PasswordField.background", INPUT_SURFACE);
        UIManager.put("PasswordField.foreground", TEXT);
        UIManager.put("PasswordField.caretForeground", ROYAL_BLUE);
        UIManager.put("ComboBox.font", BODY_FONT);
        UIManager.put("ComboBox.background", INPUT_SURFACE);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", SKY_BLUE);
        UIManager.put("ComboBox.selectionForeground", NAVY);
        UIManager.put("ComboBox.border", inputBorder);
        UIManager.put("Spinner.border", inputBorder);
        UIManager.put("Table.font", new Font("SansSerif", Font.PLAIN, 12));
        UIManager.put("Table.rowHeight", 36);
        UIManager.put("Table.background", SURFACE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", ROYAL_BLUE);
        UIManager.put("Table.selectionForeground", WHITE);
        UIManager.put("TableHeader.background", ROYAL_BLUE);
        UIManager.put("TableHeader.foreground", WHITE);
        UIManager.put("TabbedPane.background", BACKGROUND);
        UIManager.put("TabbedPane.foreground", NAVY);
        UIManager.put("TabbedPane.selected", ROYAL_BLUE);
        UIManager.put("TabbedPane.selectedForeground", WHITE);
        UIManager.put("TabbedPane.focus", AMBER);
        UIManager.put("TabbedPane.contentAreaColor", BACKGROUND);
        UIManager.put("ToolTip.background", NAVY);
        UIManager.put("ToolTip.foreground", WHITE);
    }

    public static JButton button(String text) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBackground(PRIMARY);
        button.setForeground(WHITE);
        button.setBorder(new EmptyBorder(10, 16, 10, 16));
        button.setRolloverEnabled(true);
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                if (button.isEnabled()) button.setBackground(PRIMARY_HOVER);
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(PRIMARY);
            }
        });
        return button;
    }

    /** Amber action button for important secondary actions. */
    public static JButton accentButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBackground(AMBER);
        button.setForeground(NAVY);
        button.setBorder(new EmptyBorder(10, 16, 10, 16));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) {
                if (button.isEnabled()) button.setBackground(new Color(0xF1AD43));
            }
            @Override public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(AMBER);
            }
        });
        return button;
    }

    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(BUTTON_FONT);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBackground(CARD_ALT);
        button.setForeground(NAVY);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(8, 14, 8, 14)));
        return button;
    }

    public static JLabel heading(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.BOLD, 22));
        label.setForeground(NAVY);
        return label;
    }

    public static JPanel pagePanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(BACKGROUND);
        panel.setBorder(new EmptyBorder(24, 26, 24, 26));
        return panel;
    }

    /** A rounded blue-tinted card (kept under the old name for compatibility). */
    public static JPanel whiteCard() {
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(BORDER, 18), new EmptyBorder(15, 16, 15, 16)));
        return panel;
    }

    /** Applies consistent spacing and a subtle near-white input field surface. */
    public static void styleInput(JComponent input) {
        input.setFont(BODY_FONT);
        input.setForeground(TEXT);
        input.setBackground(INPUT_SURFACE);
        input.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(8, 10, 8, 10)));
        if (input instanceof JTextField textField) {
            textField.setCaretColor(ROYAL_BLUE);
            textField.setSelectionColor(SKY_BLUE);
        }
    }

    public static String rupiah(java.math.BigDecimal value) {
        java.text.NumberFormat format = java.text.NumberFormat.getCurrencyInstance(
                java.util.Locale.forLanguageTag("id-ID"));
        format.setMaximumFractionDigits(0);
        return format.format(value == null ? java.math.BigDecimal.ZERO : value);
    }

    public static void error(Component parent, Throwable ex) {
        String message = ex.getMessage() == null
                ? ex.getClass().getSimpleName()
                : ex.getMessage();
        JOptionPane.showMessageDialog(parent, message, "Terjadi Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    public static <T> void runAsync(Component parent, Callable<T> task, Consumer<T> onSuccess) {
        runAsync(parent, task, onSuccess, cause -> error(parent, cause));
    }

    public static <T> void runAsync(Component parent, Callable<T> task, Consumer<T> onSuccess,
                                    Consumer<Throwable> onError) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    onError.accept(cause);
                }
            }
        }.execute();
    }

    public static ImageIcon imageIcon(String resource, int width, int height) {
        try {
            Image source = null;
            String fileName = resource.substring(resource.lastIndexOf('/') + 1);
            java.nio.file.Path path = java.nio.file.Path.of("Assets", fileName);
            if (java.nio.file.Files.exists(path)) {
                source = new ImageIcon(path.toString()).getImage();
            }
            if (source == null || source.getWidth(null) <= 0) {
                java.net.URL url = UIUtils.class.getResource(resource);
                if (url != null) source = new ImageIcon(url).getImage();
            }
            if (source != null && source.getWidth(null) > 0) {
                Image image = source.getScaledInstance(width, height, Image.SCALE_SMOOTH);
                return new ImageIcon(image);
            }
        } catch (Exception ignored) {
            // Fall back to a generated placeholder below.
        }

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(LIGHT_BLUE);
        graphics.fillRoundRect(0, 0, width, height, 22, 22);
        int size = Math.min(width, height);
        graphics.setColor(ROYAL_BLUE);
        graphics.fillRoundRect(width / 2 - size / 3, height / 2 - size / 3,
                2 * size / 3, 2 * size / 3, 18, 18);
        graphics.setColor(WHITE);
        graphics.setFont(new Font("SansSerif", Font.BOLD, Math.max(18, size / 3)));
        FontMetrics metrics = graphics.getFontMetrics();
        String initial = "K";
        graphics.drawString(initial,
                (width - metrics.stringWidth(initial)) / 2,
                (height + metrics.getAscent() - metrics.getDescent()) / 2);
        graphics.dispose();
        return new ImageIcon(image);
    }

    /** Lightweight custom vector icons so no external icon library is required. */
    public static Icon icon(String name, Color color, int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }

            @Override public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.setStroke(new BasicStroke(Math.max(1.7f, size / 9f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                double s = size / 24.0;
                g.scale(s, s);
                switch (name.toLowerCase()) {
                    case "dashboard" -> {
                        g.drawRoundRect(3, 3, 18, 18, 4, 4);
                        g.fillRoundRect(6, 13, 3, 5, 1, 1);
                        g.fillRoundRect(11, 9, 3, 9, 1, 1);
                        g.fillRoundRect(16, 6, 3, 12, 1, 1);
                    }
                    case "customers", "users" -> {
                        g.draw(new Ellipse2D.Double(8, 3, 8, 8));
                        g.draw(new Arc2D.Double(4, 11, 16, 11, 0, 180, Arc2D.OPEN));
                        if (name.equalsIgnoreCase("users")) {
                            g.draw(new Ellipse2D.Double(2, 6, 5, 5));
                            g.draw(new Ellipse2D.Double(17, 6, 5, 5));
                        }
                    }
                    case "services" -> {
                        Path2D drop = new Path2D.Double();
                        drop.moveTo(12, 2); drop.curveTo(9, 7, 4, 12, 4, 16);
                        drop.curveTo(4, 21, 8, 23, 12, 23); drop.curveTo(16, 23, 20, 21, 20, 16);
                        drop.curveTo(20, 12, 15, 7, 12, 2); drop.closePath();
                        g.draw(drop);
                        g.drawArc(8, 14, 8, 6, 15, 150);
                    }
                    case "orders" -> {
                        g.drawRoundRect(5, 2, 14, 20, 2, 2);
                        g.drawLine(8, 8, 16, 8); g.drawLine(8, 12, 16, 12); g.drawLine(8, 16, 14, 16);
                    }
                    case "payments" -> {
                        g.drawRoundRect(2, 5, 20, 15, 3, 3);
                        g.drawLine(3, 10, 21, 10);
                        g.fill(new Ellipse2D.Double(15, 13, 3, 3));
                    }
                    case "reports" -> {
                        g.drawLine(3, 21, 21, 21);
                        g.fillRoundRect(5, 12, 3, 8, 1, 1);
                        g.fillRoundRect(10, 7, 3, 13, 1, 1);
                        g.fillRoundRect(15, 3, 3, 17, 1, 1);
                    }
                    case "logout" -> {
                        g.drawRoundRect(3, 3, 11, 18, 2, 2);
                        g.drawLine(10, 12, 22, 12); g.drawLine(18, 8, 22, 12); g.drawLine(18, 16, 22, 12);
                    }
                    case "lock" -> {
                        g.drawRoundRect(4, 10, 16, 12, 3, 3);
                        g.drawArc(7, 2, 10, 15, 0, 180);
                        g.fill(new Ellipse2D.Double(11, 14, 2, 2));
                        g.drawLine(12, 16, 12, 18);
                    }
                    default -> g.drawRoundRect(4, 4, 16, 16, 4, 4);
                }
                g.dispose();
            }
        };
    }

    public static void styleTable(JTable table) {
        table.setFillsViewportHeight(true);
        table.setRowHeight(36);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(TABLE_GRID);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(SURFACE);
        table.setForeground(TEXT);
        table.setSelectionBackground(ROYAL_BLUE);
        table.setSelectionForeground(WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFocusable(false);
        table.setOpaque(true);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value,
                    boolean selected, boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                if (!selected) {
                    cell.setBackground(row % 2 == 0 ? SURFACE : LIGHT_BLUE);
                    cell.setForeground(TEXT);
                }
                setBorder(new EmptyBorder(2, 9, 2, 9));
                return cell;
            }
        };
        table.setDefaultRenderer(Object.class, renderer);

        JTableHeader header = table.getTableHeader();
        header.setBackground(ROYAL_BLUE);
        header.setForeground(NAVY);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        header.setReorderingAllowed(false);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, AMBER));
    }

    private static final class RoundedBorder extends AbstractBorder {
        private final Color color;
        private final int radius;
        private RoundedBorder(Color color, int radius) { this.color = color; this.radius = radius; }
        @Override public Insets getBorderInsets(Component c) { return new Insets(1, 1, 1, 1); }
        @Override public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(1, 1, 1, 1);
            return insets;
        }
        @Override public void paintBorder(Component c, Graphics graphics, int x, int y, int width, int height) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g.dispose();
        }
    }
}
