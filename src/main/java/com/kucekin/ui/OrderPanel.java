package com.kucekin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import com.kucekin.model.Customer;
import com.kucekin.model.LaundryService;
import com.kucekin.model.Order;
import com.kucekin.model.OrderStatus;
import com.kucekin.model.User;
import com.kucekin.service.CatalogService;
import com.kucekin.service.CustomerService;
import com.kucekin.service.InputValidator;
import com.kucekin.service.OrderService;
import com.kucekin.util.ReceiptPrinter;
import com.kucekin.util.UIUtils;

public class OrderPanel extends JPanel {
    private final User currentUser;
    private final CustomerService customerService = new CustomerService();
    private final CatalogService catalogService = new CatalogService();
    private final OrderService orderService = new OrderService();
    private final JComboBox<Customer> customerCombo = new JComboBox<>();
    private final JComboBox<LaundryService> serviceCombo = new JComboBox<>();
    private final JTextField quantityField = new JTextField("1", 8);
    private final JTextField notesField = new JTextField(18);
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> statusFilter = new JComboBox<>(
            new String[]{"Semua Status", "Belum Lunas", "Siap Diambil"});
    private final JCheckBox unpaidOnly = new JCheckBox("Hanya pesanan belum lunas");
    private final JLabel totalLabel = new JLabel("Rp 0");
    private final JComboBox<OrderStatus> statusCombo = new JComboBox<>(OrderStatus.values());
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] { "ID", "Kode Pesanan", "Tanggal", "Pelanggan", "Total", "Status", "Pembayaran" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private List<Customer> customers = new ArrayList<>();
    private List<LaundryService> services = new ArrayList<>();

    private record OrderPageData(List<Customer> customers,
            List<LaundryService> services,
            List<Order> orders) {
    }

    public OrderPanel(User currentUser) {
        this.currentUser = currentUser;
        setLayout(new BorderLayout(0, 16));
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(22, 24, 22, 24));

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.add(UIUtils.heading("Pesanan Laundry"));

        JLabel sub = new JLabel("Buat pesanan baru, pantau proses, dan cetak struk.");
        sub.setForeground(UIUtils.MUTED);
        header.add(sub);
        add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(buildForm(), BorderLayout.NORTH);
        UIUtils.styleTable(table);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        center.add(scroll, BorderLayout.CENTER);
        center.add(buildStatusBar(), BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);
        serviceCombo.addActionListener(e -> updateTotal());
        quantityField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                updateTotal();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                updateTotal();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                updateTotal();
            }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilters(); }
            public void removeUpdate(DocumentEvent e) { applyFilters(); }
            public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
        statusFilter.addActionListener(e -> applyFilters());
        unpaidOnly.addActionListener(e -> refreshData());
        refreshData();
    }

    private JPanel buildForm() {
        JPanel p = UIUtils.whiteCard();
        p.setLayout(new GridBagLayout());

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1;
        UIUtils.styleInput(quantityField);
        UIUtils.styleInput(notesField);
        addField(p, g, 0, "Pelanggan", customerCombo);
        addField(p, g, 1, "Layanan", serviceCombo);
        addField(p, g, 2, "Jumlah (kg/item)", quantityField);
        addField(p, g, 3, "Catatan", notesField);

        JPanel pricePanel = new JPanel(new BorderLayout(0, 5));
        pricePanel.setOpaque(true);
        pricePanel.setBackground(UIUtils.AMBER_SOFT);
        pricePanel.setBorder(new EmptyBorder(9, 12, 9, 12));

        JLabel t = new JLabel("Estimasi Total");
        t.setForeground(UIUtils.AMBER_TEXT);
        totalLabel.setFont(new Font("SansSerif", Font.BOLD, 19));
        totalLabel.setForeground(UIUtils.AMBER_TEXT);
        pricePanel.add(t, BorderLayout.NORTH);
        pricePanel.add(totalLabel, BorderLayout.CENTER);
        g.gridx = 4;
        g.gridy = 0;
        g.gridheight = 2;
        g.weightx = 0.8;
        p.add(pricePanel, g);

        JButton create = UIUtils.button("Simpan Pesanan");
        g.gridx = 4;
        g.gridy = 2;
        g.gridheight = 1;
        g.weightx = 0.8;
        p.add(create, g);
        create.addActionListener(e -> createOrder());
        return p;
    }

    private void addField(JPanel p, GridBagConstraints g, int x, String label, JComponent input) {
        JPanel field = new JPanel(new BorderLayout(0, 5));
        field.setOpaque(false);

        JLabel l = new JLabel(label);
        l.setFont(new Font("SansSerif", Font.BOLD, 11));
        l.setForeground(UIUtils.MUTED);
        field.add(l, BorderLayout.NORTH);
        field.add(input, BorderLayout.CENTER);
        g.gridx = x;
        g.gridy = 0;
        g.gridheight = 1;
        g.weightx = 1;
        p.add(field, g);
    }

    private JPanel buildStatusBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        p.setOpaque(false);
        
        JButton update = UIUtils.secondaryButton("Perbarui Status"), print = UIUtils.secondaryButton("Cetak Struk");
        p.add(new JLabel("Status baru:"));
        p.add(statusCombo);
        p.add(update);
        p.add(print);
        update.addActionListener(e -> updateStatus());
        print.addActionListener(e -> printReceipt());
        return p;
    }

    public void refreshData() {
        UIUtils.runAsync(this,
                () -> new OrderPageData(customerService.listCustomers(), catalogService.listServices(false),
                        orderService.listOrders()),
                data -> {
                    customers = data.customers();
                    services = data.services();
                    customerCombo.setModel(new DefaultComboBoxModel<>(customers.toArray(new Customer[0])));
                    serviceCombo.setModel(new DefaultComboBoxModel<>(services.toArray(new LaundryService[0])));
                    model.setRowCount(0);
                    for (Order o : data.orders())
                        model.addRow(new Object[] { o.getOrderId(), o.getOrderCode(),
                                o.getOrderDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")),
                                o.getCustomerName(), UIUtils.rupiah(o.getTotalPrice()),
                                o.getOrderStatus().getLabel(), o.getPaymentStatus().getLabel() });
                    updateTotal();
                });
    }

    private void updateTotal() {
        try {
            LaundryService s = (LaundryService) serviceCombo.getSelectedItem();
            if (s == null) {
                totalLabel.setText("Rp 0");
                return;
            }
            BigDecimal q = InputValidator.validateQuantity(InputValidator.parseQuantity(quantityField.getText()), s);
            totalLabel.setText(UIUtils.rupiah(s.calculatePrice(q)));
        } catch (Exception ex) {
            totalLabel.setText("-");
        }
    }

    private void createOrder() {
        Customer customer = (Customer) customerCombo.getSelectedItem();
        LaundryService service = (LaundryService) serviceCombo.getSelectedItem();
        if (customer == null || service == null) {
            JOptionPane.showMessageDialog(this, "Tambahkan data pelanggan dan layanan terlebih dahulu.");
            return;
        }
        try {
            BigDecimal quantity = InputValidator.parseQuantity(quantityField.getText());
            UIUtils.runAsync(this,
                    () -> orderService.createOrder(currentUser, customer, service, quantity, notesField.getText()),
                    order -> {
                        JOptionPane.showMessageDialog(this, "Pesanan berhasil dibuat.\nKode: " + order.getOrderCode()
                                + "\nTotal: " + UIUtils.rupiah(order.getTotalPrice()));
                        quantityField.setText("1");
                        notesField.setText("");
                        refreshData();
                    });
        } catch (Exception ex) {
            UIUtils.error(this, ex);
        }
    }

    private int selectedOrderId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu.");
            return -1;
        }
        return (int) model.getValueAt(table.convertRowIndexToModel(row), 0);
    }

    private void updateStatus() {
        int id = selectedOrderId();
        if (id < 0)
            return;
        OrderStatus status = (OrderStatus) statusCombo.getSelectedItem();
        UIUtils.runAsync(this, () -> {
            orderService.advanceStatus(id, status);
            return true;
        }, ok -> {
            JOptionPane.showMessageDialog(this, "Status pesanan berhasil diperbarui.");
            refreshData();
        });
    }

    private void printReceipt() {
        int id = selectedOrderId();
        if (id < 0)
            return;
        UIUtils.runAsync(this, () -> orderService.findOrder(id), order -> new ReceiptPrinter().printReceipt(order));
    }
}
