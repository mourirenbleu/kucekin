package com.kucekin.ui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import com.kucekin.service.AuthService;
import com.kucekin.util.UIUtils;

public class LoginFrame extends JFrame {
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginButton = UIUtils.button("Masuk ke Aplikasi");
    private final AuthService authService = new AuthService();

    public LoginFrame() {
        setTitle("Kucek.in | Login"); setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(780, 500); setLocationRelativeTo(null); setResizable(false);
        JPanel root = new JPanel(new GridLayout(1, 2)); root.setBackground(UIUtils.SKY_BLUE);
        JPanel brand = new JPanel(); brand.setBackground(UIUtils.ROYAL_BLUE);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(new EmptyBorder(0, 42, 45, 42));
        JPanel brandAccent = new JPanel();
        brandAccent.setBackground(UIUtils.AMBER);
        brandAccent.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandAccent.setMaximumSize(new Dimension(Integer.MAX_VALUE, 5));
        brand.add(brandAccent);
        brand.add(Box.createVerticalStrut(50));
        JLabel logo = new JLabel(UIUtils.imageIcon("/Assets/logo.png", 96, 96)); logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel brandName = new JLabel("Kucek.in"); brandName.setForeground(UIUtils.WHITE); brandName.setFont(new Font("SansSerif", Font.BOLD, 32)); brandName.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel tagline = new JLabel("Laundry management made simple."); tagline.setForeground(UIUtils.WHITE); tagline.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel illustration = new JLabel(UIUtils.imageIcon("/Assets/login-illustration.png", 220, 150)); illustration.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(logo); brand.add(Box.createVerticalStrut(18)); brand.add(brandName); brand.add(Box.createVerticalStrut(8)); brand.add(tagline); brand.add(Box.createVerticalGlue()); brand.add(illustration);

        JPanel form = new JPanel(); form.setBackground(UIUtils.CARD_BLUE); form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS)); form.setBorder(new EmptyBorder(76, 45, 45, 45));
        JLabel welcome = new JLabel("Selamat datang"); welcome.setFont(new Font("SansSerif", Font.BOLD, 25)); welcome.setForeground(UIUtils.NAVY); welcome.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel subtitle = new JLabel("Silakan masuk untuk melanjutkan."); subtitle.setForeground(UIUtils.MUTED); subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(welcome); form.add(Box.createVerticalStrut(8)); form.add(subtitle); form.add(Box.createVerticalStrut(32));
        form.add(label("Username", "customers"));
        UIUtils.styleInput(usernameField);
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        form.add(usernameField);
        form.add(Box.createVerticalStrut(17));
        form.add(label("Password", "lock"));
        UIUtils.styleInput(passwordField);
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        form.add(passwordField);
        form.add(Box.createVerticalStrut(25)); loginButton.setAlignmentX(Component.LEFT_ALIGNMENT); form.add(loginButton);
        JPanel hintPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 7));
        hintPanel.setBackground(UIUtils.AMBER_SOFT);
        hintPanel.setBorder(new EmptyBorder(2, 8, 2, 8));
        hintPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel hintIcon = new JLabel(UIUtils.icon("users", UIUtils.AMBER_TEXT, 16));
        JLabel hint = new JLabel("Akun demo: admin / admin123");
        hint.setForeground(UIUtils.AMBER_TEXT);
        hint.setFont(new Font("SansSerif", Font.BOLD, 11));
        hintPanel.add(hintIcon);
        hintPanel.add(hint);
        form.add(Box.createVerticalStrut(20)); form.add(hintPanel);
        root.add(brand); root.add(form); setContentPane(root);
        loginButton.addActionListener(e -> doLogin()); passwordField.addActionListener(e -> doLogin());
    }
    private JLabel label(String text, String iconName) {
        JLabel l = new JLabel("  " + text, UIUtils.icon(iconName, UIUtils.ROYAL_BLUE, 17), SwingConstants.LEFT);
        l.setForeground(UIUtils.TEXT);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }
    private void doLogin() {
        String username = usernameField.getText(); String password = new String(passwordField.getPassword());
        loginButton.setEnabled(false); loginButton.setText("Memeriksa...");
        UIUtils.runAsync(this, () -> authService.login(username, password), user -> {
            new MainFrame(user).setVisible(true); dispose();
        }, error -> {
            loginButton.setEnabled(true); loginButton.setText("Masuk ke Aplikasi");
            UIUtils.error(this, error);
        });
    }
}
