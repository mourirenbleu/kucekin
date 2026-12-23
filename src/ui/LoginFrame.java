package ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import service.AuthService;
import util.UIUtils;

public class LoginFrame extends JFrame {
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginButton = UIUtils.button("Masuk ke Aplikasi");
    private final AuthService authService = new AuthService();

    public LoginFrame() {
        setTitle("Kucek.in | Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(780, 500);
        setLocationRelativeTo(null);
        setResizable(false);
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(UIUtils.SKY_BLUE);
        root.add(buildBrand());
        root.add(buildForm());
        setContentPane(root);
        loginButton.addActionListener(e -> doLogin());
        passwordField.addActionListener(e -> doLogin());
    }

    private JPanel verticalPanel(Color color, EmptyBorder border) {
        JPanel panel = new JPanel();
        panel.setBackground(color);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(border);
        return panel;
    }

    private void addLeft(JPanel panel, JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(component);
    }

    private JLabel textLabel(String text, Color color, int fontStyle, int size) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(new Font("SansSerif", fontStyle, size));
        return label;
    }

    private void sizeInput(JComponent input) {
        input.setAlignmentX(Component.LEFT_ALIGNMENT);
        input.setPreferredSize(new Dimension(300, 42));
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
    }

    private JPanel buildBrand() {
        JPanel brand = verticalPanel(UIUtils.ROYAL_BLUE, new EmptyBorder(0, 42, 45, 42));
        JPanel accent = new JPanel();
        accent.setBackground(UIUtils.AMBER);
        accent.setMaximumSize(new Dimension(Integer.MAX_VALUE, 5));
        addLeft(brand, accent);
        brand.add(Box.createVerticalStrut(50));
        addLeft(brand, new JLabel(UIUtils.imageIcon("/Assets/logo.png", 96, 96)));
        brand.add(Box.createVerticalStrut(18));
        addLeft(brand, textLabel("Kucek.in", UIUtils.WHITE, Font.BOLD, 32));
        brand.add(Box.createVerticalStrut(8));
        addLeft(brand, textLabel("Laundry management made simple.", UIUtils.WHITE, Font.PLAIN, 13));
        brand.add(Box.createVerticalGlue());
        addLeft(brand, new JLabel(UIUtils.imageIcon("/Assets/login-illustration.png", 220, 150)));
        return brand;
    }

    private JPanel buildForm() {
        JPanel form = verticalPanel(UIUtils.CARD_BLUE, new EmptyBorder(76, 45, 45, 45));
        addLeft(form, textLabel("Selamat datang", UIUtils.NAVY, Font.BOLD, 25));
        form.add(Box.createVerticalStrut(8));
        addLeft(form, textLabel("Silakan masuk untuk melanjutkan.", UIUtils.MUTED, Font.PLAIN, 13));
        form.add(Box.createVerticalStrut(32));
        addLeft(form, inputLabel("Username", "customers"));
        UIUtils.styleInput(usernameField);
        sizeInput(usernameField);
        form.add(usernameField);
        form.add(Box.createVerticalStrut(17));
        addLeft(form, inputLabel("Password", "lock"));
        form.add(buildPasswordInput());
        form.add(Box.createVerticalStrut(25));
        addLeft(form, loginButton);
        return form;
    }

    private JLabel inputLabel(String text, String icon) {
        JLabel label = textLabel("  " + text, UIUtils.TEXT, Font.BOLD, 12);
        label.setIcon(UIUtils.icon(icon, UIUtils.ROYAL_BLUE, 17));
        return label;
    }

    private JPanel buildPasswordInput() {
        UIUtils.styleInput(passwordField);
        char echo = passwordField.getEchoChar();
        final char masked = echo == 0 ? '\u2022' : echo;
        passwordField.setEchoChar(masked);

        JPanel input = new JPanel(new BorderLayout());
        sizeInput(input);
        input.setBackground(UIUtils.INPUT_SURFACE);
        input.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        passwordField.setBorder(new EmptyBorder(8, 10, 8, 0));

        JToggleButton eye = new JToggleButton(UIUtils.icon("eye", UIUtils.ROYAL_BLUE, 20));
        eye.setSelectedIcon(UIUtils.icon("eye-off", UIUtils.ROYAL_BLUE, 20));
        eye.setPreferredSize(new Dimension(42, 42));
        eye.setBorderPainted(false);
        eye.setContentAreaFilled(false);
        eye.setOpaque(false);
        eye.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        eye.setToolTipText("Tampilkan password");
        eye.getAccessibleContext().setAccessibleName("Tampilkan password");
        eye.addActionListener(e -> {
            boolean visible = eye.isSelected();
            passwordField.setEchoChar(visible ? (char) 0 : masked);
            String label = visible ? "Sembunyikan password" : "Tampilkan password";
            eye.setToolTipText(label);
            eye.getAccessibleContext().setAccessibleName(label);
            passwordField.requestFocusInWindow();
        });
        input.add(passwordField, BorderLayout.CENTER);
        input.add(eye, BorderLayout.EAST);
        return input;
    }

    private void setLoginBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "Memeriksa..." : "Masuk ke Aplikasi");
    }

    private void doLogin() {
        if (!loginButton.isEnabled()) return;
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());
        setLoginBusy(true);
        UIUtils.runAsync(this, () -> authService.login(username, password), user -> {
            passwordField.setText("");
            new MainFrame(user).setVisible(true);
            dispose();
        }, error -> {
            setLoginBusy(false);
            UIUtils.error(this, error);
        });
    }
}