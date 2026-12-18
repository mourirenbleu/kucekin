package com.kucekin.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import com.kucekin.dao.ReportDAO;
import com.kucekin.model.OrderStatus;
import com.kucekin.util.UIUtils;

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

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(metric("Pelanggan Aktif", customers, "Data pelanggan", "customers", UIUtils.ROYAL_BLUE));
        cards.add(metric("Pesanan Berjalan", activeOrders, "Belum diambil", "orders", UIUtils.NAVY));
        cards.add(metric("Pesanan Selesai", completed, "Sudah diambil", "services", UIUtils.SUCCESS));
        cards.add(metric("Total Pendapatan", revenue, "Pembayaran tercatat", "payments", UIUtils.AMBER_TEXT));
        revenue.setForeground(UIUtils.AMBER_TEXT);
        content.add(cards, BorderLayout.NORTH);

        JPanel status = UIUtils.whiteCard();
        status.setLayout(new BorderLayout(0, 14));
        JLabel statusTitle = new JLabel("  Status Laundry", UIUtils.icon("reports", UIUtils.ROYAL_BLUE, 21), SwingConstants.LEFT);
        statusTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        statusTitle.setForeground(UIUtils.NAVY);
        status.add(statusTitle, BorderLayout.NORTH);

        JPanel statusGrid = new JPanel(new GridLayout(1, 4, 12, 0));
        statusGrid.setOpaque(false);
        statusGrid.add(statusItem("Antrean", received, UIUtils.ROYAL_BLUE));
        statusGrid.add(statusItem("Dicuci", washing, UIUtils.NAVY));
        statusGrid.add(statusItem("Disetrika", ironing, UIUtils.SUCCESS));
        statusGrid.add(statusItem("Siap Diambil", ready, UIUtils.AMBER_TEXT));
        status.add(statusGrid, BorderLayout.CENTER);
        content.add(status, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
        refreshData();
    }

    private JPanel buildHero() {
        JPanel hero = new JPanel(new BorderLayout(16, 0));
        hero.setOpaque(true);
        hero.setBackground(UIUtils.ROYAL_BLUE);
        hero.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, UIUtils.AMBER),
                new EmptyBorder(15, 20, 13, 20)));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel eyebrow = new JLabel("LAUNDRY MANAGEMENT SYSTEM");
        eyebrow.setForeground(UIUtils.WHITE);
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 10));
        JLabel title = new JLabel("Dashboard Kucek.in");
        title.setForeground(UIUtils.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel subtitle = new JLabel("Pantau aktivitas dan operasional laundry dalam satu tempat.");
        subtitle.setForeground(UIUtils.WHITE);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        text.add(eyebrow);
        text.add(Box.createVerticalStrut(5));
        text.add(title);
        text.add(Box.createVerticalStrut(5));
        text.add(subtitle);
        hero.add(text, BorderLayout.CENTER);

        JLabel illustration = new JLabel(UIUtils.imageIcon("/Assets/login-illustration.png", 132, 88));
        illustration.setHorizontalAlignment(SwingConstants.RIGHT);
        hero.add(illustration, BorderLayout.EAST);
        hero.setPreferredSize(new Dimension(800, 122));
        return hero;
    }

    private JPanel metric(String title, JLabel value, String foot, String iconName, Color valueColor) {
        JPanel p = UIUtils.whiteCard();
        if ("Total Pendapatan".equals(title)) p.setBackground(UIUtils.AMBER_SOFT);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel t = new JLabel("  " + title, UIUtils.icon(iconName, valueColor, 21), SwingConstants.LEFT);
        t.setForeground(UIUtils.MUTED);
        t.setFont(new Font("SansSerif", Font.BOLD, 12));
        value.setForeground(valueColor);
        value.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel f = new JLabel(foot);
        f.setForeground(UIUtils.MUTED);
        f.setFont(new Font("SansSerif", Font.PLAIN, 11));
        p.add(t);
        p.add(Box.createVerticalStrut(10));
        p.add(value);
        p.add(Box.createVerticalStrut(7));
        p.add(f);
        return p;
    }

    private JPanel statusItem(String label, JLabel value, Color valueColor) {
        JPanel p = UIUtils.whiteCard();
        p.setBackground(UIUtils.CARD_ALT);
        p.setLayout(new BorderLayout(0, 7));
        JLabel l = new JLabel(label);
        l.setForeground(UIUtils.NAVY);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        value.setFont(new Font("SansSerif", Font.BOLD, 25));
        value.setForeground(valueColor);
        p.add(l, BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        return p;
    }

    public void refreshData() {
        UIUtils.runAsync(this, () -> new Object[]{
                reportDAO.getCustomerCount(),
                reportDAO.getActiveOrderCount(),
                reportDAO.getOrderCountByStatus(OrderStatus.PICKED_UP),
                reportDAO.getAllTimeRevenue(),
                reportDAO.getOrderCountByStatus(OrderStatus.RECEIVED),
                reportDAO.getOrderCountByStatus(OrderStatus.WASHING),
                reportDAO.getOrderCountByStatus(OrderStatus.IRONING),
                reportDAO.getOrderCountByStatus(OrderStatus.READY_FOR_PICKUP)
        }, data -> {
            customers.setText(String.valueOf(data[0]));
            activeOrders.setText(String.valueOf(data[1]));
            completed.setText(String.valueOf(data[2]));
            revenue.setText(UIUtils.rupiah((BigDecimal) data[3]));
            received.setText(String.valueOf(data[4]));
            washing.setText(String.valueOf(data[5]));
            ironing.setText(String.valueOf(data[6]));
            ready.setText(String.valueOf(data[7]));
        });
    }
}
