package com.kucekin.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

import com.kucekin.model.User;
import com.kucekin.model.UserRole;
import com.kucekin.util.UIUtils;

public class MainFrame extends JFrame {
    private final User user;
    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final CustomerPanel customerPanel;
    private final ServicePanel servicePanel;
    private final OrderPanel orderPanel;
    private final PaymentPanel paymentPanel;
    private final ReportPanel reportPanel;
    private final UserManagementPanel userManagementPanel;
    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(User user) {
        this.user = user;
        this.customerPanel = new CustomerPanel(user);
        setTitle("Kucek.in | Laundry Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 720));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UIUtils.BACKGROUND);
        setLayout(new BorderLayout());

        add(buildTopBar(), BorderLayout.NORTH);
        configureTabs();
        tabs.addTab("Dashboard", UIUtils.icon("dashboard", UIUtils.AMBER, 18), dashboardPanel);
        tabs.addTab("Pelanggan", UIUtils.icon("customers", UIUtils.AMBER, 18), customerPanel);

        servicePanel = user.canManageServices() ? new ServicePanel(user) : null;
        boolean isCashier = user.getRole() == UserRole.STAFF;
        orderPanel = isCashier ? new OrderPanel(user) : null;
        paymentPanel = isCashier ? new PaymentPanel() : null;
        reportPanel = user.canViewReports() ? new ReportPanel(user) : null;
        userManagementPanel = user.canManageUsers() ? new UserManagementPanel(user) : null;
        if (servicePanel != null) {
            tabs.addTab("Layanan", UIUtils.icon("services", UIUtils.AMBER, 18), servicePanel);
        }

        if (orderPanel != null) {
            tabs.addTab("Pesanan", UIUtils.icon("orders", UIUtils.AMBER, 18), orderPanel);
            tabs.addTab("Pembayaran", UIUtils.icon("payments", UIUtils.AMBER, 18), paymentPanel);
        }
        if (reportPanel != null) {
            tabs.addTab("Laporan", UIUtils.icon("reports", UIUtils.AMBER, 18), reportPanel);
        }
        if (userManagementPanel != null) {
            tabs.addTab("Pengguna", UIUtils.icon("users", UIUtils.AMBER, 18), userManagementPanel);
        }

        add(tabs, BorderLayout.CENTER);
        tabs.addChangeListener(e -> refreshCurrentPanel());
    }

    private void configureTabs() {
        tabs.setFont(new Font("SansSerif", Font.BOLD, 12));
        tabs.setForeground(UIUtils.NAVY);
        tabs.setBackground(UIUtils.BACKGROUND);
        tabs.setOpaque(true);
        tabs.setBorder(new EmptyBorder(7, 12, 8, 12));
        tabs.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setUI(new BasicTabbedPaneUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(11, 15, 11, 15);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
                tabAreaInsets = new Insets(2, 2, 5, 2);
                contentBorderInsets = new Insets(0, 0, 0, 0);
            }

            @Override protected void paintTabBackground(Graphics graphics, int placement, int index,
                    int x, int y, int width, int height, boolean selected) {
                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(selected ? UIUtils.ROYAL_BLUE : UIUtils.CARD_ALT);
                g2.fillRoundRect(x + 2, y + 2, width - 4, height - 5, 14, 14);
                if (selected) {
                    g2.setColor(UIUtils.AMBER);
                    g2.fillRoundRect(x + 12, y + height - 6, width - 24, 3, 3, 3);
                }
                g2.dispose();
            }

            @Override protected void paintTabBorder(Graphics graphics, int placement, int index,
                    int x, int y, int width, int height, boolean selected) {
                // Rounded background above replaces the default square tab border.
            }

            @Override protected void paintContentBorder(Graphics graphics, int placement, int selectedIndex) {
                // The content panels own their blue background and spacing.
            }

            @Override protected void paintFocusIndicator(Graphics graphics, int placement,
                    Rectangle[] rects, int index, Rectangle iconRect, Rectangle textRect,
                    boolean selected) {
                // No focus outline; the selected Royal Blue tab is the focus indicator.
            }
        });
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(UIUtils.ROYAL_BLUE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, UIUtils.AMBER),
                new EmptyBorder(10, 24, 10, 24)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.setOpaque(false);
        JLabel logo = new JLabel(UIUtils.imageIcon("/Assets/logo.png", 42, 42));
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("Kucek.in");
        name.setFont(new Font("SansSerif", Font.BOLD, 20));
        name.setForeground(UIUtils.WHITE);
        JLabel tagline = new JLabel("LAUNDRY MANAGEMENT");
        tagline.setFont(new Font("SansSerif", Font.BOLD, 9));
        tagline.setForeground(UIUtils.WHITE);
        brandText.add(name);
        brandText.add(tagline);
        brand.add(logo);
        brand.add(brandText);
        bar.add(brand, BorderLayout.WEST);

        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 3));
        account.setOpaque(false);
        JPanel userInfo = new JPanel();
        userInfo.setOpaque(false);
        userInfo.setLayout(new BoxLayout(userInfo, BoxLayout.Y_AXIS));
        JLabel who = new JLabel(user.getFullName());
        who.setForeground(UIUtils.WHITE);
        who.setFont(new Font("SansSerif", Font.BOLD, 12));
        JLabel role = new JLabel(user.getRole().getLabel());
        role.setForeground(UIUtils.WHITE);
        role.setFont(new Font("SansSerif", Font.PLAIN, 11));
        userInfo.add(who);
        userInfo.add(role);

        JButton logout = UIUtils.accentButton("Keluar");
        logout.setIcon(UIUtils.icon("logout", UIUtils.NAVY, 16));
        logout.setIconTextGap(7);
        logout.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this, "Keluar dari aplikasi?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                new LoginFrame().setVisible(true);
                dispose();
            }
        });
        account.add(userInfo);
        account.add(logout);
        bar.add(account, BorderLayout.EAST);
        return bar;
    }

    private void refreshCurrentPanel() {
        Component c = tabs.getSelectedComponent();
        if (c instanceof DashboardPanel p) p.refreshData();
        else if (c instanceof CustomerPanel p) p.refreshData();
        else if (c instanceof ServicePanel p) p.refreshData();
        else if (c instanceof OrderPanel p) p.refreshData();
        else if (c instanceof PaymentPanel p) p.refreshData();
        else if (c instanceof ReportPanel p) p.refreshData();
        else if (c instanceof UserManagementPanel p) p.refreshData();
    }
}
