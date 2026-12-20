package com.kucekin.ui;

import com.kucekin.model.Customer;
import com.kucekin.model.User;
import com.kucekin.service.CustomerService;
import com.kucekin.util.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class CustomerPanel extends JPanel {
    private final User currentUser;
    private final CustomerService customerService = new CustomerService();
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Nama Pelanggan", "Nomor Telepon", "Alamat"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField searchField = new JTextField(20);
    private final JButton archiveButton = UIUtils.secondaryButton("Lihat Pelanggan Nonaktif");
    private final JButton toggleButton = UIUtils.secondaryButton("Nonaktifkan");
    private boolean showingInactive;
    private List<Customer> displayedCustomers = new ArrayList<>();

    public CustomerPanel(User currentUser) {
        super(new BorderLayout(0, 16));
        this.currentUser = currentUser;
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24, 26, 24, 26));
        JPanel header = new JPanel(new BorderLayout()); header.setOpaque(false);
        JPanel text = new JPanel(new GridLayout(2, 1)); text.setOpaque(false);
        text.add(UIUtils.heading("Data Pelanggan"));
        JLabel sub = new JLabel("Kelola pelanggan aktif dan lihat kembali pelanggan yang dinonaktifkan.");
        sub.setForeground(UIUtils.MUTED); text.add(sub); header.add(text, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false);
        JButton add = UIUtils.button("+ Tambah Pelanggan");
        JButton edit = UIUtils.secondaryButton("Edit");
        toggleButton.setEnabled(currentUser.canDeleteCustomer());
        actions.add(add); actions.add(edit); actions.add(toggleButton); actions.add(archiveButton);
        header.add(actions, BorderLayout.EAST); add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 10)); center.setOpaque(false);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)); tools.setOpaque(false);
        tools.add(new JLabel("Cari nama/telepon/alamat:")); UIUtils.styleInput(searchField); tools.add(searchField);
        center.add(tools, BorderLayout.NORTH);
        UIUtils.styleTable(table); table.setRowSorter(sorter);
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        center.add(scroll, BorderLayout.CENTER); add(center, BorderLayout.CENTER);

        add.addActionListener(e -> { if (showingInactive) return; showForm(null); });
        edit.addActionListener(e -> { Customer c = selectedCustomer(); if (c != null && !showingInactive) showForm(c); });
        toggleButton.addActionListener(e -> toggleActive());
        archiveButton.addActionListener(e -> { showingInactive = !showingInactive; updateViewControls(); refreshData(); });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applySearch(); }
            public void removeUpdate(DocumentEvent e) { applySearch(); }
            public void changedUpdate(DocumentEvent e) { applySearch(); }
        });
        updateViewControls(); refreshData();
    }

    private void updateViewControls() {
        archiveButton.setText(showingInactive ? "Kembali ke Pelanggan Aktif" : "Lihat Pelanggan Nonaktif");
        toggleButton.setText(showingInactive ? "Aktifkan Kembali" : "Nonaktifkan");
    }

    public void refreshData() {
        UIUtils.runAsync(this, () -> showingInactive ? customerService.listInactiveCustomers() : customerService.listCustomers(), customers -> {
            displayedCustomers = customers;
            model.setRowCount(0);
            for (Customer c : customers) model.addRow(new Object[]{c.getCustomerId(), c.getCustomerName(), c.getPhoneNumber(), c.getAddress()});
            applySearch();
        });
    }

    private void applySearch() {
        String q = searchField.getText().trim();
        sorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(q), 1, 2, 3));
    }

    private Customer selectedCustomer() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Pilih data pelanggan terlebih dahulu."); return null; }
        int modelRow = table.convertRowIndexToModel(row);
        int id = ((Number) model.getValueAt(modelRow, 0)).intValue();
        return displayedCustomers.stream().filter(c -> c.getCustomerId() == id).findFirst().orElse(null);
    }

    private void showForm(Customer existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.getCustomerName(), 22);
        JTextField phone = new JTextField(existing == null ? "" : existing.getPhoneNumber(), 22);
        JTextField address = new JTextField(existing == null ? "" : existing.getAddress(), 22);
        JPanel p = new JPanel(new GridLayout(0, 1, 4, 5)); p.add(new JLabel("Nama pelanggan")); p.add(name);
        p.add(new JLabel("Nomor telepon")); p.add(phone); p.add(new JLabel("Alamat")); p.add(address);
        int result = JOptionPane.showConfirmDialog(this, p, existing == null ? "Tambah Pelanggan" : "Edit Pelanggan", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;
        Customer c = new Customer(existing == null ? 0 : existing.getCustomerId(), name.getText(), phone.getText(), address.getText());
        UIUtils.runAsync(this, () -> { if (existing == null) customerService.createCustomer(c); else customerService.updateCustomer(c); return true; }, ok -> refreshData());
    }

    private void toggleActive() {
        Customer c = selectedCustomer(); if (c == null) return;
        String action = showingInactive ? "aktifkan kembali" : "nonaktifkan";
        int ok = JOptionPane.showConfirmDialog(this,
                "Apakah Anda yakin ingin " + action + " pelanggan " + c.getCustomerName() + "?",
                "Konfirmasi Perubahan Status", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return;
        UIUtils.runAsync(this, () -> {
            if (showingInactive) customerService.reactivateCustomer(c.getCustomerId());
            else customerService.deactivateCustomer(currentUser, c.getCustomerId());
            return true;
        }, result -> { JOptionPane.showMessageDialog(this, "Status pelanggan berhasil diperbarui."); refreshData(); });
    }
}
