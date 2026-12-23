package ui;

import model.Customer;
import model.User;
import service.CustomerService;
import util.UIUtils;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;
import java.util.regex.Pattern;

public class CustomerPanel extends JPanel {
    private final User currentUser;
    private final CustomerService customerService = new CustomerService();
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Nama Pelanggan", "Nomor Telepon", "Alamat"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField searchField = new JTextField(20);
    private final JButton addButton = UIUtils.button("+ Tambah Pelanggan");
    private final JButton editButton = UIUtils.secondaryButton("Edit");
    private final JButton archiveButton = UIUtils.secondaryButton("Lihat Pelanggan Nonaktif");
    private final JButton toggleButton = UIUtils.secondaryButton("Nonaktifkan");
    private boolean showingInactive;
    private List<Customer> displayedCustomers = List.of();
    private int refreshVersion;

    public CustomerPanel(User currentUser) {
        super(new BorderLayout(0, 16));
        this.currentUser = currentUser;
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24, 26, 24, 26));
        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        connectEvents();
        updateViewControls();
        refreshData();
    }

    private JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private JPanel buildHeader() {
        JPanel header = panel(new BorderLayout());
        JPanel text = panel(new GridLayout(2, 1));
        text.add(UIUtils.heading("Data Pelanggan"));
        JLabel sub = new JLabel(currentUser.canManageCustomers()
                ? "Kelola pelanggan aktif dan nonaktif."
                : "Lihat data pelanggan aktif dan nonaktif.");
        sub.setForeground(UIUtils.MUTED);
        text.add(sub);
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        if (currentUser.canManageCustomers()) {
            actions.add(addButton);
            actions.add(editButton);
            actions.add(toggleButton);
        }
        actions.add(archiveButton);
        header.add(text, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildContent() {
        JPanel content = panel(new BorderLayout(0, 10));
        JPanel tools = panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        UIUtils.styleInput(searchField);
        tools.add(new JLabel("Cari nama/telepon/alamat:"));
        tools.add(searchField);
        UIUtils.styleTable(table);
        table.setRowSorter(sorter);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        content.add(tools, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        return content;
    }

    private void connectEvents() {
        addButton.addActionListener(e -> showForm(null));
        editButton.addActionListener(e -> {
            Customer c = selectedCustomer();
            if (c != null) showForm(c);
        });
        toggleButton.addActionListener(e -> toggleActive());
        archiveButton.addActionListener(e -> {
            showingInactive = !showingInactive;
            updateViewControls();
            refreshData();
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applySearch(); }
            public void removeUpdate(DocumentEvent e) { applySearch(); }
            public void changedUpdate(DocumentEvent e) { applySearch(); }
        });
    }

    private void updateViewControls() {
        addButton.setEnabled(currentUser.canManageCustomers() && !showingInactive);
        editButton.setEnabled(currentUser.canManageCustomers() && !showingInactive);
        toggleButton.setEnabled(currentUser.canManageCustomers() && currentUser.canDeleteCustomer());
        archiveButton.setText(showingInactive ? "Kembali ke Pelanggan Aktif" : "Lihat Pelanggan Nonaktif");
        toggleButton.setText(showingInactive ? "Aktifkan Kembali" : "Nonaktifkan");
    }

    public void refreshData() {
        boolean inactive = showingInactive;
        int request = ++refreshVersion;
        displayedCustomers = List.of();
        model.setRowCount(0);
        UIUtils.runAsync(this, () -> inactive ? customerService.listInactiveCustomers() : customerService.listCustomers(),
                customers -> {
                    if (request != refreshVersion) return;
                    displayedCustomers = customers;
                    for (Customer c : customers) {
                        model.addRow(new Object[]{c.getCustomerId(), c.getCustomerName(), c.getPhoneNumber(), c.getAddress()});
                    }
                    applySearch();
                });
    }

    private void applySearch() {
        String query = searchField.getText().trim();
        sorter.setRowFilter(query.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(query), 1, 2, 3));
    }

    private Customer selectedCustomer() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih data pelanggan terlebih dahulu.");
            return null;
        }
        return displayedCustomers.get(table.convertRowIndexToModel(row));
    }

    private void showForm(Customer existing) {
        if (!currentUser.canManageCustomers() || showingInactive) return;
        boolean isNew = existing == null;
        JTextField name = new JTextField(isNew ? "" : existing.getCustomerName(), 22);
        JTextField phone = new JTextField(isNew ? "" : existing.getPhoneNumber(), 22);
        JTextField address = new JTextField(isNew ? "" : existing.getAddress(), 22);
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 5));
        form.add(new JLabel("Nama pelanggan")); form.add(name);
        form.add(new JLabel("Nomor telepon")); form.add(phone);
        form.add(new JLabel("Alamat")); form.add(address);
        int answer = JOptionPane.showConfirmDialog(this, form, isNew ? "Tambah Pelanggan" : "Edit Pelanggan",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) return;
        Customer c = new Customer(isNew ? 0 : existing.getCustomerId(), name.getText(), phone.getText(), address.getText());
        UIUtils.runAsync(this, () -> {
            if (isNew) customerService.createCustomer(currentUser, c);
            else customerService.updateCustomer(currentUser, c);
            return true;
        }, result -> refreshData());
    }

    private void toggleActive() {
        if (!currentUser.canManageCustomers() || !currentUser.canDeleteCustomer()) return;
        Customer c = selectedCustomer();
        if (c == null) return;
        boolean reactivate = showingInactive;
        String action = reactivate ? "aktifkan kembali" : "nonaktifkan";
        int answer = JOptionPane.showConfirmDialog(this, "Apakah Anda yakin ingin " + action + " pelanggan " + c.getCustomerName() + "?",
                "Konfirmasi Perubahan Status", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;
        UIUtils.runAsync(this, () -> {
            if (reactivate) customerService.reactivateCustomer(currentUser, c.getCustomerId());
            else customerService.deactivateCustomer(currentUser, c.getCustomerId());
            return true;
        }, result -> {
            JOptionPane.showMessageDialog(this, "Status pelanggan berhasil diperbarui.");
            refreshData();
        });
    }
}