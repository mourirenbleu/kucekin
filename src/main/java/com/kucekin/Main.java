package com.kucekin;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import com.kucekin.config.DatabaseInitializer;
import com.kucekin.ui.LoginFrame;
import com.kucekin.util.UIUtils;

public class Main {
    public static void main(String[] args) {
        UIUtils.applyLookAndFeel();
        try {
            DatabaseInitializer.initialize();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> {  
                JOptionPane.showMessageDialog(null,
                        "Aplikasi tidak dapat terhubung ke MySQL.\n\n" + ex.getMessage() +
                                "\n\nPeriksa MySQL Server dan konfigurasi config/db.properties.",
                        "Koneksi Database Gagal", JOptionPane.ERROR_MESSAGE);
            });
            ex.printStackTrace();
        }
    }
}
