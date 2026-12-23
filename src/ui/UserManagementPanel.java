package ui;

import model.User;
import model.UserRole;
import service.AuthService;
import util.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class UserManagementPanel extends JPanel {
    private final User currentUser;
    private final AuthService authService = new AuthService();
    private List<User> users = List.of();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Nama Lengkap", "Username", "Role"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JButton addButton = UIUtils.button("+ Tambah Kasir");
    private final JButton resetButton = UIUtils.secondaryButton("Reset Password");
    private final JButton toggleButton = UIUtils.secondaryButton("Nonaktifkan");
    private final JButton archiveButton = UIUtils.secondaryButton("Lihat Pengguna Nonaktif");
    private boolean showingInactive;
    private boolean busy;

    public UserManagementPanel(User currentUser) {
        super(new BorderLayout(0, 16));
        this.currentUser = currentUser;
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24, 26, 24, 26));
        add(buildHeader(), BorderLayout.NORTH);
        UIUtils.styleTable(table);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        add(scroll, BorderLayout.CENTER);

        addButton.addActionListener(e -> addUser());
        resetButton.addActionListener(e -> resetPassword());
        toggleButton.addActionListener(e -> toggleUser());
        archiveButton.addActionListener(e -> {
            showingInactive = !showingInactive;
            refreshData();
        });
        refreshData();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(UIUtils.heading("Manajemen Pengguna"));
        JLabel subtitle = new JLabel("Kelola akun dan status akses Kasir.");
        subtitle.setForeground(UIUtils.MUTED);
        text.add(subtitle);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(addButton);
        actions.add(resetButton);
        actions.add(toggleButton);
        actions.add(archiveButton);
        header.add(text, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private void updateControls() {
        boolean canManage = currentUser.canManageUsers();
        addButton.setEnabled(canManage && !busy && !showingInactive);
        resetButton.setEnabled(canManage && !busy && !showingInactive);
        toggleButton.setEnabled(canManage && !busy);
        archiveButton.setEnabled(canManage && !busy);
        archiveButton.setText(showingInactive ? "Kembali ke Pengguna Aktif" : "Lihat Pengguna Nonaktif");
        toggleButton.setText(showingInactive ? "Aktifkan Kembali" : "Nonaktifkan");
    }

    public void refreshData() {
        if (busy) return;
        busy = true;
        updateControls();
        users = List.of();
        model.setRowCount(0);
        boolean inactive = showingInactive;
        UIUtils.runAsync(this, () -> inactive ? authService.listInactiveUsers(currentUser)
                : authService.listUsers(currentUser), list -> {
            users = list;
            for (User user : list) {
                model.addRow(new Object[]{user.getUserId(), user.getFullName(),
                        user.getUsername(), user.getRole().getLabel()});
            }
            busy = false;
            updateControls();
        }, this::showError);
    }

    private User selectedStaff() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih akun Kasir terlebih dahulu.");
            return null;
        }
        User user = users.get(table.convertRowIndexToModel(row));
        if (user.getRole() != UserRole.STAFF) {
            JOptionPane.showMessageDialog(this, "Akun Admin utama tidak dapat diubah dari panel ini.");
            return null;
        }
        return user;
    }

    private void addUser() {
        if (busy || showingInactive || !currentUser.canManageUsers()) return;
        JTextField name = new JTextField(18);
        JTextField username = new JTextField(18);
        JPasswordField password = new JPasswordField(18);
        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.add(new JLabel("Nama lengkap")); form.add(name);
        form.add(new JLabel("Username")); form.add(username);
        form.add(new JLabel("Password (minimal 6 karakter)")); form.add(password);

        if (JOptionPane.showConfirmDialog(this, form, "Tambah Akun Kasir",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        String fullName = name.getText(), userName = username.getText();
        String pass = new String(password.getPassword());
        password.setText("");
        busy = true;
        updateControls();
        UIUtils.runAsync(this, () -> {
            authService.createStaff(currentUser, fullName, userName, pass);
            return true;
        }, ok -> finishChange("Akun Kasir berhasil ditambahkan."), this::showError);
    }

    private void resetPassword() {
        if (busy || showingInactive || !currentUser.canManageUsers()) return;
        User target = selectedStaff();
        if (target == null) return;
        JPasswordField password = new JPasswordField(18);
        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.add(new JLabel("Reset password Kasir: " + target.getUsername()));
        form.add(new JLabel("Masukkan password Admin yang sedang login"));
        form.add(password);
        int answer = JOptionPane.showConfirmDialog(this, form, "Verifikasi Admin",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;
        String adminPassword = new String(password.getPassword());
        password.setText("");

        busy = true;
        updateControls();
        UIUtils.runAsync(this, () -> {
            authService.verifyAdminPassword(currentUser, adminPassword);
            return true;
        }, ok -> showNewPassword(target, adminPassword), this::showError);
    }

    private void showNewPassword(User target, String adminPassword) {
        JPasswordField password = new JPasswordField(18);
        JPasswordField confirmation = new JPasswordField(18);
        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.add(new JLabel("Password baru untuk " + target.getUsername() + " (min. 6 karakter)"));
        form.add(password);
        form.add(new JLabel("Konfirmasi password baru"));
        form.add(confirmation);

        while (true) {
            int answer = JOptionPane.showConfirmDialog(this, form, "Password Baru Kasir",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                password.setText("");
                confirmation.setText("");
                busy = false;
                updateControls();
                return;
            }
            String newPassword = new String(password.getPassword());
            String confirm = new String(confirmation.getPassword());
            password.setText("");
            confirmation.setText("");
            if (newPassword.isBlank() || newPassword.length() < 6) {
                JOptionPane.showMessageDialog(this, "Password minimal 6 karakter.");
                continue;
            }
            if (!newPassword.equals(confirm)) {
                JOptionPane.showMessageDialog(this, "Konfirmasi password tidak sama.");
                continue;
            }

            UIUtils.runAsync(this, () -> {
                authService.resetStaffPassword(currentUser, target.getUserId(), adminPassword, newPassword);
                return true;
            }, ok -> finishChange("Password Kasir berhasil diubah."), this::showError);
            return;
        }
    }

    private void toggleUser() {
        if (busy || !currentUser.canManageUsers()) return;
        User target = selectedStaff();
        if (target == null) return;
        boolean activate = showingInactive;
        String action = activate ? "aktifkan kembali" : "nonaktifkan";
        int answer = JOptionPane.showConfirmDialog(this,
                "Apakah Anda yakin ingin " + action + " akun " + target.getUsername() + "?",
                "Konfirmasi Perubahan Status", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        busy = true;
        updateControls();
        UIUtils.runAsync(this, () -> {
            if (activate) authService.reactivateStaff(currentUser, target.getUserId());
            else authService.deactivateStaff(currentUser, target.getUserId());
            return true;
        }, ok -> finishChange("Status pengguna berhasil diperbarui."), this::showError);
    }

    private void finishChange(String message) {
        busy = false;
        refreshData();
        JOptionPane.showMessageDialog(this, message);
    }

    private void showError(Throwable error) {
        busy = false;
        updateControls();
        UIUtils.error(this, error);
    }
}