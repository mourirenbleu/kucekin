package ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import model.User;
import model.UserRole;
import util.UIUtils;

public class MainFrame extends JFrame {
    private final User user;
    private final JTabbedPane tabs = new JTabbedPane();

    public MainFrame(User user) {
        this.user = user;
        setTitle("Kucek.in | Laundry Management");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 720));
        setSize(1280, 800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(UIUtils.BACKGROUND);
        setLayout(new BorderLayout());
        add(buildTopBar(), BorderLayout.NORTH);
        configureTabs();
        buildTabs();
        add(tabs, BorderLayout.CENTER);
        updateTabColors();
        tabs.addChangeListener(e -> {
            updateTabColors();
            refreshCurrentPanel();
        });
    }

    private void buildTabs() {
        addTab("Dashboard", "dashboard", new DashboardPanel());
        addTab("Pelanggan", "customers", new CustomerPanel(user));
        if (user.canManageServices()) {
            addTab("Layanan", "services", new ServicePanel(user));
        }
        if (user.getRole() == UserRole.STAFF) {
            addTab("Pesanan", "orders", new OrderPanel(user));
        }
        if (user.canViewReports()) {
            addTab("Laporan", "reports", new ReportPanel(user));
        }
        if (user.canManageUsers()) {
            addTab("Pengguna", "users", new UserManagementPanel(user));
        }
    }

    private void addTab(String title, String icon, JPanel panel) {
        tabs.addTab(title, UIUtils.icon(icon, UIUtils.AMBER, 18), panel);
    }

    private void updateTabColors() {
        int selected = tabs.getSelectedIndex();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.setForegroundAt(i, i == selected ? UIUtils.WHITE : UIUtils.NAVY);
        }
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
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(selected ? UIUtils.ROYAL_BLUE : UIUtils.CARD_ALT);
                g.fillRoundRect(x + 2, y + 2, width - 4, height - 5, 14, 14);
                if (selected) {
                    g.setColor(UIUtils.AMBER);
                    g.fillRoundRect(x + 12, y + height - 6, width - 24, 3, 3, 3);
                }
                g.dispose();
            }

            @Override protected void paintTabBorder(Graphics g, int placement, int index,
                    int x, int y, int width, int height, boolean selected) {}

            @Override protected void paintContentBorder(Graphics g, int placement, int selectedIndex) {}

            @Override protected void paintFocusIndicator(Graphics g, int placement, Rectangle[] rects,
                    int index, Rectangle iconRect, Rectangle textRect, boolean selected) {}
        });
    }

    private JPanel transparentPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private JPanel textPair(String first, int firstSize, String second, int secondSize, int secondStyle) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(first);
        title.setFont(new Font("SansSerif", Font.BOLD, firstSize));
        title.setForeground(UIUtils.WHITE);
        JLabel subtitle = new JLabel(second);
        subtitle.setFont(new Font("SansSerif", secondStyle, secondSize));
        subtitle.setForeground(UIUtils.WHITE);
        panel.add(title);
        panel.add(subtitle);
        return panel;
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(UIUtils.ROYAL_BLUE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, UIUtils.AMBER),
                new EmptyBorder(10, 24, 10, 24)));
        JPanel brand = transparentPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        brand.add(new JLabel(UIUtils.imageIcon("/Assets/logo.png", 42, 42)));
        brand.add(textPair("Kucek.in", 20, "LAUNDRY MANAGEMENT", 9, Font.BOLD));
        bar.add(brand, BorderLayout.WEST);

        JPanel account = transparentPanel(new FlowLayout(FlowLayout.RIGHT, 12, 3));
        account.add(textPair(user.getFullName(), 12, user.getRole().getLabel(), 11, Font.PLAIN));
        JButton logout = UIUtils.accentButton("Keluar");
        logout.setIcon(UIUtils.icon("logout", UIUtils.NAVY, 16));
        logout.setIconTextGap(7);
        logout.addActionListener(e -> logout());
        account.add(logout);
        bar.add(account, BorderLayout.EAST);
        return bar;
    }

    private void logout() {
        int answer = JOptionPane.showConfirmDialog(this,
                "Keluar dari aplikasi?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            new LoginFrame().setVisible(true);
            dispose();
        }
    }

    private void refreshCurrentPanel() {
        Component panel = tabs.getSelectedComponent();
        if (panel instanceof DashboardPanel p) p.refreshData();
        else if (panel instanceof CustomerPanel p) p.refreshData();
        else if (panel instanceof ServicePanel p) p.refreshData();
        else if (panel instanceof OrderPanel p) p.refreshData();
        else if (panel instanceof ReportPanel p) p.refreshData();
        else if (panel instanceof UserManagementPanel p) p.refreshData();
    }
}