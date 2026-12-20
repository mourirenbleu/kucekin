package com.kucekin.ui;

import com.kucekin.model.*;
import com.kucekin.service.CustomerService;
import com.kucekin.service.CatalogService;
import com.kucekin.service.InputValidator;
import com.kucekin.service.OrderService;
import com.kucekin.util.ReceiptPrinter;
import com.kucekin.util.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class OrderPanel extends JPanel {
    private final User currentUser;
    private final CustomerService customerService = new CustomerService();
    private final CatalogService catalogService = new CatalogService();
    private final OrderService orderService = new OrderService();
    private final JTextField customerSearch = new JTextField(20);
    private Customer selectedCustomer;
    private final JPopupMenu customerPopup = new JPopupMenu();
    private final JList<Customer> customerSuggestions = new JList<>();
    private boolean updatingCustomerSearch = false;
    private final JComboBox<LaundryService> serviceCombo = new JComboBox<>();
    private final JTextField quantityField = new JTextField("1", 8);
    private final JTextField notesField = new JTextField(18);
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"Semua Status", "Antrean", "Dicuci", "Disetrika", "Siap Diambil", "Sudah Diambil"});
    private final JCheckBox unpaidOnly = new JCheckBox("Hanya pesanan belum lunas");
    private final JLabel totalLabel = new JLabel("Rp 0");
    private final JLabel clockLabel = new JLabel();
    private final javax.swing.Timer clockTimer = new javax.swing.Timer(1000, e -> clockLabel.setText(java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy  HH:mm:ss"))));
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Kode Pesanan", "Tanggal", "Pelanggan", "Telepon", "Total", "Catatan", "Status", "Pembayaran", "Detail Pesanan", "Cetak Struk"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return c == 7; }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private List<Customer> customers = new ArrayList<>();
    private List<LaundryService> services = new ArrayList<>();
    private record OrderPageData(List<Customer> customers, List<LaundryService> services, List<Order> orders) {}

    public OrderPanel(User currentUser) {
        this.currentUser = currentUser;
        setLayout(new BorderLayout(0, 14)); setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(20, 22, 20, 22));
        JPanel header = new JPanel(new GridLayout(2, 1)); header.setOpaque(false);
        header.add(UIUtils.heading("Pesanan Laundry"));
        clockLabel.setFont(new Font("SansSerif", Font.BOLD, 13)); clockLabel.setForeground(UIUtils.PRIMARY);
        JPanel headingLine = new JPanel(new BorderLayout()); headingLine.setOpaque(false); headingLine.add(UIUtils.heading("Pesanan Laundry"), BorderLayout.WEST); headingLine.add(clockLabel, BorderLayout.EAST);
        header.removeAll(); header.add(headingLine); clockTimer.start(); clockLabel.setText(java.time.LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy  HH:mm:ss")));
        JLabel sub = new JLabel("Kelola pesanan, pembayaran, detail transaksi, dan cetak struk dalam satu halaman.");
        sub.setForeground(UIUtils.MUTED); header.add(sub); add(header, BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout(0, 10)); center.setOpaque(false);
        JPanel north = new JPanel(new BorderLayout(0, 8)); north.setOpaque(false);
        north.add(buildForm(), BorderLayout.NORTH); north.add(buildTableTools(), BorderLayout.SOUTH); center.add(north, BorderLayout.NORTH);
        UIUtils.styleTable(table); table.setRowSorter(sorter); table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getColumnModel().getColumn(0).setMinWidth(0); table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(1).setPreferredWidth(175);
        table.getColumnModel().getColumn(2).setPreferredWidth(155);
        table.getColumnModel().getColumn(3).setPreferredWidth(175);
        table.getColumnModel().getColumn(4).setPreferredWidth(125);
        table.getColumnModel().getColumn(5).setPreferredWidth(135);
        table.getColumnModel().getColumn(6).setPreferredWidth(115);
        table.getColumnModel().getColumn(9).setPreferredWidth(115);
        table.getColumnModel().getColumn(10).setPreferredWidth(100);
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        center.add(scroll, BorderLayout.CENTER); add(center, BorderLayout.CENTER);
        installInlineEditors();
        serviceCombo.addActionListener(e -> updateTotal());
        quantityField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateTotal(); } public void removeUpdate(DocumentEvent e) { updateTotal(); } public void changedUpdate(DocumentEvent e) { updateTotal(); }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilters(); } public void removeUpdate(DocumentEvent e) { applyFilters(); } public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
        customerSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { showCustomerSuggestions(); } public void removeUpdate(DocumentEvent e) { showCustomerSuggestions(); } public void changedUpdate(DocumentEvent e) { showCustomerSuggestions(); }
        });
        customerSuggestions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        customerSuggestions.setVisibleRowCount(6);
        customerSuggestions.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 1) chooseCustomerSuggestion(); }});
        customerPopup.setFocusable(false); customerPopup.add(new JScrollPane(customerSuggestions));
        customerSearch.addActionListener(e -> chooseCustomerSuggestion());
        customerSearch.addFocusListener(new java.awt.event.FocusAdapter() { @Override public void focusLost(java.awt.event.FocusEvent e) { SwingUtilities.invokeLater(() -> { if (!customerPopup.isFocusOwner() && !customerSuggestions.isFocusOwner()) customerPopup.setVisible(false); }); }});
        statusFilter.addActionListener(e -> applyFilters()); unpaidOnly.addActionListener(e -> refreshData());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint()), col = table.columnAtPoint(e.getPoint());
                if (row < 0 || col < 0) return;
                table.setRowSelectionInterval(row, row);
                if (col == 6) showFullNote();
                else if (col == 9) showDetails();
                else if (col == 10) printOrPayReceipt();
            }
        });
        refreshData();
    }

    private JPanel buildForm() {
        JPanel p = UIUtils.whiteCard(); p.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints(); g.insets = new Insets(4, 5, 4, 5); g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        UIUtils.styleInput(quantityField); UIUtils.styleInput(notesField); UIUtils.styleInput(customerSearch);
        addField(p, g, 0, "Cari & pilih pelanggan", customerSearch);
        addField(p, g, 2, "Layanan", serviceCombo); addField(p, g, 3, "Jumlah (kg/item)", quantityField); addField(p, g, 4, "Catatan", notesField);
        JPanel pricePanel = new JPanel(new BorderLayout(0, 5)); pricePanel.setBackground(UIUtils.AMBER_SOFT); pricePanel.setBorder(new EmptyBorder(8, 10, 8, 10));
        JLabel t = new JLabel("Estimasi Total"); t.setForeground(UIUtils.AMBER_TEXT); totalLabel.setFont(new Font("SansSerif", Font.BOLD, 18)); totalLabel.setForeground(UIUtils.AMBER_TEXT);
        pricePanel.add(t, BorderLayout.NORTH); pricePanel.add(totalLabel, BorderLayout.CENTER);
        g.gridx = 5; g.gridy = 0; g.gridheight = 2; g.weightx = .7; p.add(pricePanel, g);
        JButton create = UIUtils.button("Simpan Pesanan"); g.gridx = 5; g.gridy = 2; g.gridheight = 1; p.add(create, g); create.addActionListener(e -> createOrder());
        return p;
    }
    private void addField(JPanel p, GridBagConstraints g, int x, String label, JComponent input) {
        JPanel field = new JPanel(new BorderLayout(0, 4)); field.setOpaque(false); JLabel l = new JLabel(label);
        l.setFont(new Font("SansSerif", Font.BOLD, 10)); l.setForeground(UIUtils.MUTED); field.add(l, BorderLayout.NORTH); field.add(input, BorderLayout.CENTER);
        g.gridx = x; g.gridy = 0; g.gridheight = 1; g.weightx = 1; p.add(field, g);
    }
    private JPanel buildTableTools() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0)); p.setOpaque(false); p.add(new JLabel("Cari pesanan:")); UIUtils.styleInput(searchField); p.add(searchField); p.add(statusFilter); p.add(unpaidOnly); return p;
    }
    private void installInlineEditors() {
        JComboBox<String> statusEditor = new JComboBox<>(java.util.Arrays.stream(OrderStatus.values()).map(OrderStatus::getLabel).toArray(String[]::new));
        table.getColumnModel().getColumn(7).setCellEditor(new DefaultCellEditor(statusEditor));
        table.getColumnModel().getColumn(7).setPreferredWidth(125);
        table.getColumnModel().getColumn(8).setPreferredWidth(115);
        model.addTableModelListener(e -> {
            if (e.getType() != javax.swing.event.TableModelEvent.UPDATE || e.getColumn() != 7) return;
            int r = e.getFirstRow(); if (r < 0 || r >= model.getRowCount()) return;
            int id = ((Number) model.getValueAt(r, 0)).intValue();
            String value = String.valueOf(model.getValueAt(r, e.getColumn()));
            if (e.getColumn() == 7) {
                OrderStatus target = java.util.Arrays.stream(OrderStatus.values()).filter(x -> x.getLabel().equals(value)).findFirst().orElse(null);
                int ok = JOptionPane.showConfirmDialog(this, "Ubah status pesanan menjadi '" + value + "'?", "Konfirmasi Status", JOptionPane.YES_NO_OPTION);
                if (ok != JOptionPane.YES_OPTION) { refreshData(); return; }
                UIUtils.runAsync(this, () -> orderService.advanceStatus(id, target), updated -> { JOptionPane.showMessageDialog(this, "Status pesanan berhasil diperbarui."); refreshData(); });
            }
        });
    }

    public void refreshData() {
        UIUtils.runAsync(this, () -> new OrderPageData(customerService.listCustomers(), catalogService.listServices(false),
                unpaidOnly.isSelected() ? orderService.listUnpaidOrders() : orderService.listOrders()), data -> {
            customers = data.customers(); services = data.services(); filterCustomers();
            serviceCombo.setModel(new DefaultComboBoxModel<>(services.toArray(new LaundryService[0])));
            model.setRowCount(0);
            for (Order o : data.orders()) {
                String note = o.getNotes() == null ? "" : o.getNotes().trim();
                model.addRow(new Object[]{o.getOrderId(), o.getOrderCode(), o.getOrderDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")),
                        o.getCustomerName(), o.getCustomerPhone(), UIUtils.rupiah(o.getTotalPrice()), truncate(note, 28),
                        o.getOrderStatus().getLabel(), o.getPaymentStatus().getLabel(), "Lihat Detail", "Cetak"});
            }
            updateTotal(); applyFilters();
        });
    }
    private void filterCustomers() {
        customers = customers.stream().filter(Customer::isActive).toList();
    }
    private void showCustomerSuggestions() {
        if (updatingCustomerSearch) return;
        // Perubahan teks manual membatalkan pilihan lama agar customer_id selalu valid.
        selectedCustomer = null;
        String q = customerSearch.getText().trim().toLowerCase();
        if (q.isEmpty()) { customerPopup.setVisible(false); return; }
        List<Customer> matches = customers.stream().filter(Customer::isActive)
                .filter(c -> (c.getCustomerName() + " " + c.getPhoneNumber()).toLowerCase().contains(q)).limit(8).toList();
        customerSuggestions.setListData(matches.toArray(new Customer[0]));
        if (matches.isEmpty() || !customerSearch.isShowing()) { customerPopup.setVisible(false); return; }
        customerSuggestions.setSelectedIndex(0);
        customerPopup.setPopupSize(Math.max(customerSearch.getWidth(), 260), Math.min(150, matches.size() * 25 + 8));
        customerPopup.show(customerSearch, 0, customerSearch.getHeight());
    }
    private void chooseCustomerSuggestion() {
        Customer c = customerSuggestions.getSelectedValue();
        if (c == null || !c.isActive()) return;
        updatingCustomerSearch = true;
        customerSearch.setText(c.getCustomerName() + " - " + c.getPhoneNumber());
        selectedCustomer = c;
        updatingCustomerSearch = false;
        customerPopup.setVisible(false);
    }
    private void applyFilters() {
        List<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>(); String q = searchField.getText().trim();
        if (!q.isEmpty()) filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(q), 1, 3, 4));
        String selected = (String) statusFilter.getSelectedItem();
        if (selected != null && !"Semua Status".equals(selected)) filters.add(RowFilter.regexFilter("(?i)^" + Pattern.quote(selected) + "$", 7));
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }
    private void updateTotal() {
        try { LaundryService s = (LaundryService) serviceCombo.getSelectedItem(); if (s == null) { totalLabel.setText("Rp 0"); return; }
            BigDecimal q = InputValidator.validateQuantity(InputValidator.parseQuantity(quantityField.getText()), s); totalLabel.setText(UIUtils.rupiah(s.calculatePrice(q)));
        } catch (Exception ex) { totalLabel.setText("-"); }
    }
    private void createOrder() {
        Customer customer = selectedCustomer; LaundryService service = (LaundryService) serviceCombo.getSelectedItem();
        if (customer == null || service == null) { JOptionPane.showMessageDialog(this, "Pilih pelanggan aktif dan layanan terlebih dahulu."); return; }
        try { BigDecimal quantity = InputValidator.parseQuantity(quantityField.getText());
            UIUtils.runAsync(this, () -> orderService.createOrder(currentUser, customer, service, quantity, notesField.getText()), order -> {
                JOptionPane.showMessageDialog(this, "Pesanan berhasil dibuat.\nKode: " + order.getOrderCode() + "\nWaktu: " + order.getOrderDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")) + "\nTotal: " + UIUtils.rupiah(order.getTotalPrice()));
                quantityField.setText("1"); notesField.setText(""); customerSearch.setText(""); selectedCustomer = null; refreshData();
            });
        } catch (Exception ex) { UIUtils.error(this, ex); }
    }
    private int selectedOrderId() {
        int row = table.getSelectedRow(); if (row < 0) { JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu."); return -1; }
        return ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).intValue();
    }
    private void showFullNote() {
        int id = selectedOrderId(); if (id < 0) return;
        UIUtils.runAsync(this, () -> orderService.findOrder(id), order -> JOptionPane.showMessageDialog(this,
                order.getNotes() == null || order.getNotes().isBlank() ? "Tidak ada catatan." : order.getNotes(), "Catatan Pesanan", JOptionPane.INFORMATION_MESSAGE));
    }
    private void showDetails() {
        int id = selectedOrderId();
        if (id < 0) return;
        UIUtils.runAsync(this, () -> orderService.findOrder(id), this::showDetailsDialog);
    }

    private void showDetailsDialog(Order order) {
        JTextArea details = new JTextArea(buildDetailText(order), 15, 54);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane detailScroll = new JScrollPane(details);
        detailScroll.setPreferredSize(new Dimension(590, 300));
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(detailScroll);

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            JOptionPane.showMessageDialog(this, content, "Detail Pesanan", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        content.add(Box.createVerticalStrut(10));
        content.add(new JSeparator());
        content.add(Box.createVerticalStrut(8));
        JLabel paymentTitle = new JLabel("PEMBAYARAN PESANAN");
        paymentTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
        content.add(paymentTitle);
        content.add(Box.createVerticalStrut(8));

        JComboBox<PaymentMethod> method = new JComboBox<>(PaymentMethod.values());
        JTextField cash = new JTextField(16);
        JLabel cashLabel = new JLabel("Uang diterima (Rp):");
        JLabel change = new JLabel("Kembalian: -");
        JLabel total = new JLabel("Total yang harus dibayar: " + UIUtils.rupiah(order.getTotalPrice()));
        total.setFont(new Font("SansSerif", Font.BOLD, 13));
        JPanel paymentFields = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 6, 5, 6); g.anchor = GridBagConstraints.WEST; g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0; g.gridy = 0; paymentFields.add(new JLabel("Metode pembayaran:"), g);
        g.gridx = 1; paymentFields.add(method, g);
        g.gridx = 0; g.gridy++; paymentFields.add(cashLabel, g);
        g.gridx = 1; paymentFields.add(cash, g);
        g.gridx = 1; g.gridy++; paymentFields.add(change, g);
        content.add(total);
        content.add(paymentFields);

        Runnable updateChange = () -> {
            boolean isCash = method.getSelectedItem() == PaymentMethod.CASH;
            cashLabel.setVisible(isCash); cash.setVisible(isCash); change.setVisible(isCash);
            if (isCash) {
                try {
                    String raw = cash.getText().trim().replace(".", "").replace(",", "");
                    BigDecimal received = raw.isEmpty() ? BigDecimal.ZERO : new BigDecimal(raw);
                    BigDecimal difference = received.subtract(order.getTotalPrice());
                    change.setText(difference.signum() < 0 ? "Uang kurang: " + UIUtils.rupiah(difference.abs())
                            : "Kembalian: " + UIUtils.rupiah(difference));
                } catch (NumberFormatException ex) { change.setText("Nominal tidak valid"); }
            }
            paymentFields.revalidate(); paymentFields.repaint();
        };
        method.addActionListener(e -> updateChange.run());
        cash.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateChange.run(); }
            public void removeUpdate(DocumentEvent e) { updateChange.run(); }
            public void changedUpdate(DocumentEvent e) { updateChange.run(); }
        });
        updateChange.run();

        int result = JOptionPane.showConfirmDialog(this, content, "Detail Pesanan dan Pembayaran",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;
        PaymentMethod selectedMethod = (PaymentMethod) method.getSelectedItem();
        BigDecimal received = null;
        if (selectedMethod == PaymentMethod.CASH) {
            try {
                String raw = cash.getText().trim().replace(".", "").replace(",", "");
                if (raw.isEmpty()) throw new NumberFormatException();
                received = new BigDecimal(raw);
                if (received.compareTo(order.getTotalPrice()) < 0) {
                    JOptionPane.showMessageDialog(this, "Uang diterima masih kurang dari total pembayaran."); return;
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Masukkan nominal uang diterima yang valid."); return;
            }
        }
        BigDecimal finalReceived = received;
        UIUtils.runAsync(this, () -> orderService.recordPayment(order.getOrderId(), selectedMethod, finalReceived), payment -> {
            String message = "Pembayaran berhasil dicatat.\nMetode: " + selectedMethod.getLabel();
            if (selectedMethod == PaymentMethod.CASH) {
                message += "\nUang diterima: " + UIUtils.rupiah(payment.getCashReceived())
                        + "\nKembalian: " + UIUtils.rupiah(payment.getChangeAmount());
            }
            JOptionPane.showMessageDialog(this, message, "Pembayaran Berhasil", JOptionPane.INFORMATION_MESSAGE);
            refreshData();
            UIUtils.runAsync(this, () -> orderService.findOrder(order.getOrderId()), this::showDetailsDialog);
        });
    }

    private String buildDetailText(Order order) {
        StringBuilder b = new StringBuilder();
        b.append("DETAIL PESANAN\n")
                .append("Kode: ").append(order.getOrderCode()).append("\n")
                .append("Tanggal: ").append(order.getOrderDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss"))).append("\n")
                .append("Pelanggan: ").append(order.getCustomerName()).append("\n")
                .append("Telepon: ").append(order.getCustomerPhone()).append("\n\nRINCIAN LAYANAN\n");
        for (OrderDetail d : order.getDetails()) {
            b.append("- ").append(d.getServiceName()).append(" | ").append(d.getQuantity()).append(" ")
                    .append(d.getPricingUnit()).append(" x ").append(UIUtils.rupiah(d.getUnitPriceSnapshot()))
                    .append(" = ").append(UIUtils.rupiah(d.getSubtotal())).append("\n");
        }
        b.append("\nTotal: ").append(UIUtils.rupiah(order.getTotalPrice()))
                .append("\nStatus: ").append(order.getOrderStatus().getLabel())
                .append("\nPembayaran: ").append(order.getPaymentStatus().getLabel());
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            b.append("\nMetode pembayaran: ").append(order.getPaymentMethod() == null ? "-" : order.getPaymentMethod().getLabel());
            if (order.getPaymentMethod() == PaymentMethod.CASH && order.getCashReceived() != null) {
                b.append("\nUang diterima: ").append(UIUtils.rupiah(order.getCashReceived()))
                        .append("\nKembalian: ").append(UIUtils.rupiah(order.getChangeAmount()));
            }
            if (order.getPaymentDate() != null) b.append("\nWaktu pembayaran: ")
                    .append(order.getPaymentDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")));
        }
        b.append("\nCatatan: ").append(order.getNotes() == null ? "-" : order.getNotes());
        return b.toString();
    }
    private void printOrPayReceipt() {
        int id = selectedOrderId();
        if (id < 0) return;
        UIUtils.runAsync(this, () -> orderService.findOrder(id), order -> {
            if (order.getPaymentStatus() != PaymentStatus.PAID) {
                JOptionPane.showMessageDialog(this,
                        "Pesanan ini belum lunas. Buka Detail Pesanan untuk memilih metode pembayaran dan mencatat pembayaran.",
                        "Pesanan Belum Lunas", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            // Payment details are loaded from the saved payment record by OrderDAO,
            // so reprinting does not ask the cashier to enter payment a second time.
            new ReceiptPrinter().printReceipt(order);
        });
    }

    private static String truncate(String text, int max) { if (text == null || text.isBlank()) return "-"; return text.length() <= max ? text : text.substring(0, max - 3) + "..."; }
}
