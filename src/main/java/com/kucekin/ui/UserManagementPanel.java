package com.kucekin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.kucekin.model.User;
import com.kucekin.service.AuthService;
import com.kucekin.util.UIUtils;

public class UserManagementPanel extends JPanel {
    private final User currentUser;
    private final AuthService authService = new AuthService();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] { "ID", "Nama Lengkap", "Username", "Role" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public UserManagementPanel(User currentUser) {
        super(new BorderLayout(0, 16));
        this.currentUser = currentUser;
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24, 26, 24, 26));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel t = new JPanel(new GridLayout(2, 1));
        t.setOpaque(false);
        t.add(UIUtils.heading("Manajemen Pengguna"));

        JLabel sub = new JLabel("Admin dapat menambahkan akun Kasir dan mengelola aksesnya.");
        sub.setForeground(UIUtils.MUTED);
        t.add(sub);
        header.add(t, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        
        JButton add = UIUtils.button("+ Tambah Kasir"), reset = UIUtils.secondaryButton("Reset Password"),
                disable = UIUtils.secondaryButton("Nonaktifkan");
        buttons.add(add);
        buttons.add(reset);
        buttons.add(disable);
        header.add(buttons, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        UIUtils.styleTable(table);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add.addActionListener(e -> addUser());
        reset.addActionListener(e -> resetPassword());
        disable.addActionListener(e -> deactivate());
        refreshData();
    }

    public void refreshData() {
        UIUtils.runAsync(this, () -> authService.listUsers(currentUser), list -> {
            model.setRowCount(0);
            for (User u : list)
                model.addRow(new Object[] { u.getUserId(), u.getFullName(), u.getUsername(), u.getRole().getLabel() });
        });
    }

    private int selectedId() {
        int r = table.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Pilih akun Kasir terlebih dahulu.");
            return -1;
        }
        if (!"Kasir".equals(model.getValueAt(table.convertRowIndexToModel(r), 3))) {
            JOptionPane.showMessageDialog(this, "Akun Admin utama tidak dapat diubah dari panel ini.");
            return -1;
        }
        return (int) model.getValueAt(table.convertRowIndexToModel(r), 0);
    }

    private void addUser() {
        JTextField name = new JTextField(18), username = new JTextField(18);
        JPasswordField password = new JPasswordField(18);
        JPanel p = new JPanel(new GridLayout(0, 1, 5, 5));
        p.add(new JLabel("Nama lengkap"));
        p.add(name);
        p.add(new JLabel("Username"));
        p.add(username);
        p.add(new JLabel("Password"));
        p.add(password);
        if (JOptionPane.showConfirmDialog(this, p, "Tambah Akun Kasir",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
            return;
        String pass = new String(password.getPassword());
        UIUtils.runAsync(this, () -> {
            authService.createStaff(currentUser, name.getText(), username.getText(), pass);
            return true;
        }, ok -> refreshData());
    }

    private void resetPassword() {
        int id = selectedId();
        if (id < 0)
            return;
        JPasswordField p = new JPasswordField(18);
        if (JOptionPane.showConfirmDialog(this, p, "Masukkan Password Baru (min. 6 karakter)",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
            return;
        String pass = new String(p.getPassword());
        UIUtils.runAsync(this, () -> {
            authService.resetStaffPassword(currentUser, id, pass);
            return true;
        }, ok -> JOptionPane.showMessageDialog(this, "Password berhasil diubah."));
    }

    private void deactivate() {
        int id = selectedId();
        if (id < 0)
            return;
        if (JOptionPane.showConfirmDialog(this, "Nonaktifkan akun Kasir ini?", "Konfirmasi",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
            UIUtils.runAsync(this, () -> {
                authService.deactivateStaff(currentUser, id);
                return true;
            }, ok -> refreshData());
    }
}
