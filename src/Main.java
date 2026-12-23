import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import db.DatabaseInitializer;
import ui.LoginFrame;
import util.UIUtils;

public class Main {
    public static void main(String[] args) {
        UIUtils.applyLookAndFeel();

        try {
            DatabaseInitializer.initialize();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        } catch (Exception ex) {
            ex.printStackTrace();
            String message = "Aplikasi tidak dapat terhubung ke MySQL.\n\n"
                    + ex.getMessage()
                    + "\n\nPeriksa MySQL Server dan konfigurasi config/db.properties.";
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null, message, "Koneksi Database Gagal", JOptionPane.ERROR_MESSAGE));
        }
    }
}