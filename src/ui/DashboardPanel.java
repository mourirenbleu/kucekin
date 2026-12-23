package ui;

import java.awt.*;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import dao.ReportDAO;
import model.OrderStatus;
import util.UIUtils;

public class DashboardPanel extends JPanel {
    private final ReportDAO reportDAO = new ReportDAO();
    private final JLabel customers = new JLabel("-");
    private final JLabel activeOrders = new JLabel("-");
    private final JLabel completed = new JLabel("-");
    private final JLabel revenue = new JLabel("-");
    private final JLabel received = new JLabel("-");
    private final JLabel washing = new JLabel("-");
    private final JLabel ironing = new JLabel("-");
    private final JLabel ready = new JLabel("-");

    public DashboardPanel() {
        super(new BorderLayout(0, 18));
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(22, 26, 24, 26));

        add(buildHero(), BorderLayout.NORTH);
        JPanel content = transparentPanel(new BorderLayout(0, 18));
        content.add(buildMetrics(), BorderLayout.NORTH);
        content.add(buildStatus(), BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
        refreshData();
    }

    private JPanel transparentPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private JLabel style(JLabel label, Color color, int fontStyle, int size) {
        label.setForeground(color);
        label.setFont(new Font("SansSerif", fontStyle, size));
        return label;
    }

    private JPanel buildHero() {
        JPanel hero = new JPanel(new BorderLayout(16, 0));
        hero.setBackground(UIUtils.ROYAL_BLUE);
        hero.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, UIUtils.AMBER),
                new EmptyBorder(15, 20, 13, 20)));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(style(new JLabel("LAUNDRY MANAGEMENT SYSTEM"), UIUtils.WHITE, Font.BOLD, 10));
        text.add(Box.createVerticalStrut(5));
        text.add(style(new JLabel("Dashboard Kucek.in"), UIUtils.WHITE, Font.BOLD, 25));
        text.add(Box.createVerticalStrut(5));
        text.add(style(new JLabel("Pantau aktivitas dan operasional laundry dalam satu tempat."),
                UIUtils.WHITE, Font.PLAIN, 12));

        JLabel illustration = new JLabel(UIUtils.imageIcon("/Assets/login-illustration.png", 132, 88));
        illustration.setHorizontalAlignment(SwingConstants.RIGHT);
        hero.add(text, BorderLayout.CENTER);
        hero.add(illustration, BorderLayout.EAST);
        hero.setPreferredSize(new Dimension(800, 122));
        return hero;
    }

    private JPanel buildMetrics() {
        JPanel cards = transparentPanel(new GridLayout(1, 4, 14, 0));
        cards.add(metric("Pelanggan Aktif", customers, "Data pelanggan", "customers", UIUtils.ROYAL_BLUE));
        cards.add(metric("Pesanan Berjalan", activeOrders, "Belum diambil", "orders", UIUtils.NAVY));
        cards.add(metric("Pesanan Selesai", completed, "Sudah diambil", "services", UIUtils.SUCCESS));
        cards.add(metric("Total Pendapatan", revenue, "Pembayaran tercatat", "payments", UIUtils.AMBER_TEXT));
        return cards;
    }

    private JPanel metric(String title, JLabel value, String foot, String iconName, Color color) {
        JPanel card = UIUtils.whiteCard();
        if (value == revenue) card.setBackground(UIUtils.AMBER_SOFT);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel("  " + title, UIUtils.icon(iconName, color, 21), SwingConstants.LEFT);
        card.add(style(heading, UIUtils.MUTED, Font.BOLD, 12));
        card.add(Box.createVerticalStrut(10));
        card.add(style(value, color, Font.BOLD, 25));
        card.add(Box.createVerticalStrut(7));
        card.add(style(new JLabel(foot), UIUtils.MUTED, Font.PLAIN, 11));
        return card;
    }

    private JPanel buildStatus() {
        JPanel status = UIUtils.whiteCard();
        status.setLayout(new BorderLayout(0, 14));
        JLabel title = new JLabel("  Status Laundry", UIUtils.icon("reports", UIUtils.ROYAL_BLUE, 21), SwingConstants.LEFT);
        status.add(style(title, UIUtils.NAVY, Font.BOLD, 16), BorderLayout.NORTH);

        JPanel grid = transparentPanel(new GridLayout(1, 4, 12, 0));
        grid.add(statusItem("Antrean", received, UIUtils.ROYAL_BLUE));
        grid.add(statusItem("Dicuci", washing, UIUtils.NAVY));
        grid.add(statusItem("Disetrika", ironing, UIUtils.SUCCESS));
        grid.add(statusItem("Siap Diambil", ready, UIUtils.AMBER_TEXT));
        status.add(grid, BorderLayout.CENTER);
        return status;
    }

    private JPanel statusItem(String text, JLabel value, Color color) {
        JPanel card = UIUtils.whiteCard();
        card.setBackground(UIUtils.CARD_ALT);
        card.setLayout(new BorderLayout(0, 7));
        card.add(style(new JLabel(text), UIUtils.NAVY, Font.BOLD, 12), BorderLayout.NORTH);
        card.add(style(value, color, Font.BOLD, 25), BorderLayout.CENTER);
        return card;
    }

    public void refreshData() {
        UIUtils.runAsync(this, () -> Map.of(
                customers, String.valueOf(reportDAO.getCustomerCount()),
                activeOrders, String.valueOf(reportDAO.getActiveOrderCount()),
                completed, String.valueOf(reportDAO.getOrderCountByStatus(OrderStatus.PICKED_UP)),
                revenue, UIUtils.rupiah(reportDAO.getAllTimeRevenue()),
                received, String.valueOf(reportDAO.getOrderCountByStatus(OrderStatus.RECEIVED)),
                washing, String.valueOf(reportDAO.getOrderCountByStatus(OrderStatus.WASHING)),
                ironing, String.valueOf(reportDAO.getOrderCountByStatus(OrderStatus.IRONING)),
                ready, String.valueOf(reportDAO.getOrderCountByStatus(OrderStatus.READY_FOR_PICKUP))
        ), data -> {
            for (Map.Entry<JLabel, String> item : data.entrySet()) {
                item.getKey().setText(item.getValue());
            }
        });
    }
}