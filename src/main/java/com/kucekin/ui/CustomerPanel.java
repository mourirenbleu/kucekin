package com.kucekin.ui;

import com.kucekin.model.Customer;
import com.kucekin.model.User;
import com.kucekin.service.CustomerService;
import com.kucekin.util.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class CustomerPanel extends JPanel {
    private final User currentUser;
    private final CustomerService customerService = new CustomerService();
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "Nama Pelanggan", "Nomor Telepon", "Alamat"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);

    public CustomerPanel(User currentUser) {
        super(new BorderLayout(0, 16));
        this.currentUser = currentUser; setBackground(UIUtils.BACKGROUND); setBorder(new EmptyBorder(24, 26, 24, 26));
        JPanel header = new JPanel(new BorderLayout()); header.setOpaque(false);
        JPanel text = new JPanel(new GridLayout(2, 1)); text.setOpaque(false);
        text.add(UIUtils.heading("Data Pelanggan")); JLabel sub = new JLabel("Kelola informasi pelanggan laundry."); sub.setForeground(UIUtils.MUTED); text.add(sub);
        header.add(text, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false);
        JButton add = UIUtils.button("+ Tambah Pelanggan"), edit = UIUtils.secondaryButton("Edit"), remove = UIUtils.secondaryButton("Nonaktifkan");
        remove.setEnabled(currentUser.canDeleteCustomer());
        actions.add(add); actions.add(edit); actions.add(remove); header.add(actions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        UIUtils.styleTable(table); JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        add(scroll, BorderLayout.CENTER);
        add.addActionListener(e -> showForm(null)); edit.addActionListener(e -> showForm(selectedCustomer()));
        remove.addActionListener(e -> deactivate()); refreshData();
    }
    public void refreshData() {
        UIUtils.runAsync(this, customerService::listCustomers, customers -> {
            model.setRowCount(0);
            for (Customer c : customers) model.addRow(new Object[]{c.getCustomerId(), c.getCustomerName(), c.getPhoneNumber(), c.getAddress()});
        });
    }
    private Customer selectedCustomer() {
        int row = table.getSelectedRow(); if (row < 0) { JOptionPane.showMessageDialog(this, "Pilih data pelanggan terlebih dahulu."); return null; }
        int id = (int) model.getValueAt(table.convertRowIndexToModel(row), 0);
        try { return customerService.findCustomer(id); } catch (Exception ex) { UIUtils.error(this, ex); return null; }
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
    private void deactivate() {
        Customer c = selectedCustomer(); if (c == null) return;
        int ok = JOptionPane.showConfirmDialog(this, "Nonaktifkan pelanggan " + c.getCustomerName() + "?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (ok == JOptionPane.YES_OPTION) UIUtils.runAsync(this, () -> { customerService.deactivateCustomer(currentUser, c.getCustomerId()); return true; }, result -> refreshData());
    }
}
