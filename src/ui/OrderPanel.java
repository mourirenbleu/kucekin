package ui;

import exception.ValidationException;
import model.*;
import service.CustomerService;
import service.CatalogService;
import service.InputValidator;
import service.OrderService;
import util.ReceiptPrinter;
import util.UIUtils;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class OrderPanel extends JPanel {
    private static final DateTimeFormatter ORDER_DATE =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
    private static final DateTimeFormatter CLOCK_DATE =
            DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy  HH:mm:ss");
    private static final int NOTES = 6, STATUS = 7, DETAIL = 9, PRINT = 10;

    private final User currentUser;
    private final CustomerService customerService;
    private final CatalogService catalogService;
    private final OrderService orderService;
    private final ReceiptPrinter receiptPrinter = new ReceiptPrinter();
    private final JTextField customerSearch = new JTextField(20);
    private final JPopupMenu customerPopup = new JPopupMenu();
    private final JList<Customer> customerSuggestions = new JList<>();
    private List<Customer> customers = List.of();
    private Customer selectedCustomer;
    private boolean choosingCustomer;
    private final JComboBox<LaundryService> serviceCombo = new JComboBox<>();
    private final JTextField quantityField = new JTextField("1", 8);
    private final JTextField notesField = new JTextField(18);
    private final JTextField searchField = new JTextField(18);
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final JCheckBox unpaidOnly = new JCheckBox("Hanya pesanan belum lunas");
    private final JLabel totalLabel = new JLabel("Rp 0");
    private final JLabel clockLabel = new JLabel();
    private final JButton saveButton = UIUtils.button("Simpan Pesanan");
    private int refreshVersion;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Kode Pesanan", "Tanggal", "Pelanggan", "Telepon", "Total",
                    "Catatan", "Status", "Pembayaran", "Detail Pesanan", "Cetak Struk"}, 0) {
        @Override public boolean isCellEditable(int row, int col) { return col == STATUS; }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private record PageData(List<Customer> customers, List<LaundryService> services, List<Order> orders) {}

    public OrderPanel(User currentUser) {
        this(currentUser, new CustomerService(), new CatalogService(), new OrderService());
    }

    OrderPanel(User currentUser, CustomerService customerService,
               CatalogService catalogService, OrderService orderService) {
        this.currentUser = currentUser;
        this.customerService = customerService;
        this.catalogService = catalogService;
        this.orderService = orderService;
        setLayout(new BorderLayout(0, 14));
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(20, 22, 20, 22));
        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        connectEvents();
        refreshData();
    }

    private JPanel transparentPanel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private JPanel buildHeader() {
        JPanel header = transparentPanel(new GridLayout(2, 1));
        JPanel title = transparentPanel(new BorderLayout());
        title.add(UIUtils.heading("Pesanan Laundry"), BorderLayout.WEST);
        clockLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        clockLabel.setForeground(UIUtils.PRIMARY);
        title.add(clockLabel, BorderLayout.EAST);
        clockLabel.setText(LocalDateTime.now().format(CLOCK_DATE));
        Timer clock = new Timer(1000, e -> clockLabel.setText(LocalDateTime.now().format(CLOCK_DATE)));
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) clock.start(); else clock.stop();
            }
        });
        header.add(title);
        JLabel subtitle = new JLabel("Kelola pesanan, pembayaran, detail transaksi, dan cetak struk dalam satu halaman.");
        subtitle.setForeground(UIUtils.MUTED);
        header.add(subtitle);
        return header;
    }

    private JPanel buildContent() {
        JPanel content = transparentPanel(new BorderLayout(0, 10));
        JPanel top = transparentPanel(new BorderLayout(0, 8));
        top.add(buildForm(), BorderLayout.NORTH);
        JPanel filters = transparentPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        statusFilter.addItem("Semua Status");
        for (OrderStatus status : OrderStatus.values()) statusFilter.addItem(status.getLabel());
        UIUtils.styleInput(searchField);
        filters.add(new JLabel("Cari pesanan:"));
        filters.add(searchField);
        filters.add(statusFilter);
        filters.add(unpaidOnly);
        top.add(filters, BorderLayout.SOUTH);
        content.add(top, BorderLayout.NORTH);

        UIUtils.styleTable(table);
        table.setRowSorter(sorter);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {0, 175, 155, 175, 125, 135, 115, 125, 115, 115, 100};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(STATUS).setCellEditor(
                new DefaultCellEditor(new JComboBox<>(OrderStatus.values())));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        content.add(scroll, BorderLayout.CENTER);
        return content;
    }

    private JPanel buildForm() {
        JPanel form = UIUtils.whiteCard();
        form.setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 5, 4, 5);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTH;
        g.weightx = 1;
        g.gridy = 0;
        String[] labels = {"Cari & pilih pelanggan", "Layanan", "Jumlah (kg/item)", "Catatan"};
        JComponent[] inputs = {customerSearch, serviceCombo, quantityField, notesField};
        for (int i = 0; i < inputs.length; i++) {
            if (inputs[i] instanceof JTextField) UIUtils.styleInput(inputs[i]);
            JPanel field = transparentPanel(new BorderLayout(0, 4));
            JLabel label = new JLabel(labels[i]);
            label.setFont(new Font("SansSerif", Font.BOLD, 10));
            label.setForeground(UIUtils.MUTED);
            field.add(label, BorderLayout.NORTH);
            field.add(inputs[i], BorderLayout.CENTER);
            g.gridx = i;
            form.add(field, g);
        }
        JPanel price = new JPanel(new BorderLayout(0, 5));
        price.setBackground(UIUtils.AMBER_SOFT);
        price.setBorder(new EmptyBorder(8, 10, 8, 10));
        JLabel title = new JLabel("Estimasi Total");
        title.setForeground(UIUtils.AMBER_TEXT);
        totalLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        totalLabel.setForeground(UIUtils.AMBER_TEXT);
        price.add(title, BorderLayout.NORTH);
        price.add(totalLabel, BorderLayout.CENTER);
        g.gridx = 4; g.gridy = 0; g.weightx = .7;
        form.add(price, g);
        g.gridy = 1;
        form.add(saveButton, g);
        return form;
    }

    private void connectEvents() {
        saveButton.addActionListener(e -> createOrder());
        serviceCombo.addActionListener(e -> updateTotal());
        onTextChange(quantityField, this::updateTotal);
        onTextChange(customerSearch, this::showCustomerSuggestions);
        onTextChange(searchField, this::applyFilters);
        statusFilter.addActionListener(e -> applyFilters());
        unpaidOnly.addActionListener(e -> refreshData());
        model.addTableModelListener(e -> {
            if (e.getType() == TableModelEvent.UPDATE && e.getColumn() == STATUS) {
                changeStatus(e.getFirstRow());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0 || col < 0) return;
                table.setRowSelectionInterval(row, row);
                if (col == NOTES) withSelectedOrder(OrderPanel.this::showFullNote);
                if (col == DETAIL) withSelectedOrder(OrderPanel.this::showDetailsDialog);
                if (col == PRINT) withSelectedOrder(OrderPanel.this::printReceipt);
            }
        });
        customerSuggestions.setVisibleRowCount(6);
        customerSuggestions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        customerPopup.setFocusable(false);
        customerPopup.add(new JScrollPane(customerSuggestions));
        customerSuggestions.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { chooseCustomer(); }
        });
        customerSearch.addActionListener(e -> chooseCustomer());
        customerSearch.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                SwingUtilities.invokeLater(() -> {
                    if (!customerPopup.isFocusOwner() && !customerSuggestions.isFocusOwner())
                        customerPopup.setVisible(false);
                });
            }
        });
    }

    private void onTextChange(JTextField field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { action.run(); }
            @Override public void removeUpdate(DocumentEvent e) { action.run(); }
            @Override public void changedUpdate(DocumentEvent e) { action.run(); }
        });
    }

    public void refreshData() {
        boolean onlyUnpaid = unpaidOnly.isSelected();
        int request = ++refreshVersion;
        UIUtils.runAsync(this, () -> new PageData(customerService.listCustomers(),
                catalogService.listServices(false),
                onlyUnpaid ? orderService.listUnpaidOrders() : orderService.listOrders()),
                data -> {
                    if (request != refreshVersion) return;
                    customers = data.customers();
                    if (selectedCustomer != null) {
                        int selectedId = selectedCustomer.getCustomerId();
                        selectedCustomer = null;
                        for (Customer c : customers) {
                            if (c.isActive() && c.getCustomerId() == selectedId) {
                                selectedCustomer = c;
                                break;
                            }
                        }
                        if (selectedCustomer == null) customerSearch.setText("");
                    }
                    serviceCombo.setModel(new DefaultComboBoxModel<>(data.services().toArray(new LaundryService[0])));
                    model.setRowCount(0);
                    for (Order o : data.orders()) {
                        model.addRow(new Object[]{o.getOrderId(), o.getOrderCode(), o.getOrderDate().format(ORDER_DATE),
                                o.getCustomerName(), o.getCustomerPhone(), UIUtils.rupiah(o.getTotalPrice()),
                                shortNote(o.getNotes()), o.getOrderStatus(), o.getPaymentStatus().getLabel(),
                                "Lihat Detail", "Cetak"});
                    }
                    updateTotal();
                    applyFilters();
                });
    }

    private void applyFilters() {
        List<RowFilter<DefaultTableModel, Integer>> filters = new ArrayList<>();
        String query = searchField.getText().trim();
        if (!query.isEmpty()) filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(query), 1, 3, 4));
        String status = (String) statusFilter.getSelectedItem();
        if (status != null && !"Semua Status".equals(status)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(status) + "$", STATUS));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    private void showCustomerSuggestions() {
        if (choosingCustomer) return;
        selectedCustomer = null;
        String query = customerSearch.getText().trim().toLowerCase();
        List<Customer> matches = new ArrayList<>();
        if (!query.isEmpty()) {
            for (Customer c : customers) {
                if (c.isActive() && c.toString().toLowerCase().contains(query)) matches.add(c);
                if (matches.size() == 8) break;
            }
        }
        customerSuggestions.setListData(matches.toArray(new Customer[0]));
        if (matches.isEmpty() || !customerSearch.isShowing()) {
            customerPopup.setVisible(false);
            return;
        }
        customerSuggestions.setSelectedIndex(0);
        customerPopup.setPopupSize(Math.max(customerSearch.getWidth(), 260),
                Math.min(150, matches.size() * 25 + 8));
        customerPopup.show(customerSearch, 0, customerSearch.getHeight());
    }

    private void chooseCustomer() {
        Customer customer = customerSuggestions.getSelectedValue();
        if (customer == null || !customer.isActive()) return;
        choosingCustomer = true;
        selectedCustomer = customer;
        customerSearch.setText(customer.toString());
        choosingCustomer = false;
        customerPopup.setVisible(false);
    }

    private LaundryService selectedService() {
        return (LaundryService) serviceCombo.getSelectedItem();
    }

    private BigDecimal readQuantity(LaundryService service) {
        return InputValidator.validateQuantity(InputValidator.parseQuantity(quantityField.getText()), service);
    }

    private void updateTotal() {
        LaundryService service = selectedService();
        if (service == null) {
            totalLabel.setText("Rp 0");
            return;
        }
        try {
            totalLabel.setText(UIUtils.rupiah(service.calculatePrice(readQuantity(service))));
        } catch (ValidationException ex) {
            totalLabel.setText("-");
        }
    }

    private void createOrder() {
        Customer customer = selectedCustomer;
        LaundryService service = selectedService();
        if (customer == null || service == null) {
            showMessage("Pilih pelanggan aktif dan layanan terlebih dahulu.");
            return;
        }
        try {
            BigDecimal quantity = readQuantity(service);
            String notes = notesField.getText();
            saveButton.setEnabled(false);
            UIUtils.runAsync(this, () -> orderService.createOrder(currentUser, customer, service, quantity, notes),
                    order -> {
                        saveButton.setEnabled(true);
                        showMessage("Pesanan berhasil dibuat.\nKode: " + order.getOrderCode()
                                + "\nWaktu: " + order.getOrderDate().format(ORDER_DATE)
                                + "\nTotal: " + UIUtils.rupiah(order.getTotalPrice()));
                        quantityField.setText("1");
                        notesField.setText("");
                        customerSearch.setText("");
                        selectedCustomer = null;
                        refreshData();
                    },
                    error -> { saveButton.setEnabled(true); UIUtils.error(this, error); });
        } catch (ValidationException ex) {
            UIUtils.error(this, ex);
        }
    }

    private void changeStatus(int row) {
        if (row < 0 || row >= model.getRowCount()) return;
        int id = (int) model.getValueAt(row, 0);
        OrderStatus target = (OrderStatus) model.getValueAt(row, STATUS);
        int answer = JOptionPane.showConfirmDialog(this, "Ubah status pesanan menjadi '" + target + "'?",
                "Konfirmasi Status", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            refreshData();
            return;
        }
        UIUtils.runAsync(this, () -> orderService.advanceStatus(id, target), updated -> {
            showMessage("Status pesanan berhasil diperbarui.");
            refreshData();
        }, error -> { UIUtils.error(this, error); refreshData(); });
    }

    private void withSelectedOrder(Consumer<Order> action) {
        int row = table.getSelectedRow();
        if (row < 0) return;
        int id = (int) model.getValueAt(table.convertRowIndexToModel(row), 0);
        UIUtils.runAsync(this, () -> orderService.findOrder(id), action);
    }

    private void showFullNote(Order order) {
        String note = order.getNotes();
        JOptionPane.showMessageDialog(this, note == null || note.isBlank() ? "Tidak ada catatan." : note,
                "Catatan Pesanan", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showDetailsDialog(Order order) {
        String summary = "Telepon: " + order.getCustomerPhone() + "\nWaktu pesanan: "
                + order.getOrderDate().format(ORDER_DATE) + "\n\n"
                + receiptPrinter.formatReceipt(order);
        JTextArea text = new JTextArea(summary, 15, 54);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane details = new JScrollPane(text);
        details.setPreferredSize(new Dimension(590, 300));
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            JOptionPane.showMessageDialog(this, details, "Detail Pesanan", JOptionPane.INFORMATION_MESSAGE);
        } else {
            showPaymentDialog(order, details);
        }
    }

    private void showPaymentDialog(Order order, JScrollPane details) {
        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.add(details, BorderLayout.CENTER);
        JComboBox<PaymentMethod> method = new JComboBox<>(PaymentMethod.values());
        JTextField cash = new JTextField(16);
        JLabel change = new JLabel("Kembalian: -");
        JPanel cashFields = new JPanel(new GridLayout(0, 2, 6, 6));
        cashFields.add(new JLabel("Uang diterima (Rp):"));
        cashFields.add(cash);
        cashFields.add(new JLabel(""));
        cashFields.add(change);
        JPanel methodFields = new JPanel(new GridLayout(1, 2, 6, 6));
        methodFields.add(new JLabel("Metode pembayaran:"));
        methodFields.add(method);
        JPanel payment = new JPanel(new BorderLayout(0, 8));
        payment.setBorder(BorderFactory.createTitledBorder("Pembayaran Pesanan"));
        payment.add(new JLabel("Total yang harus dibayar: " + UIUtils.rupiah(order.getTotalPrice())), BorderLayout.NORTH);
        payment.add(methodFields, BorderLayout.CENTER);
        payment.add(cashFields, BorderLayout.SOUTH);
        content.add(payment, BorderLayout.SOUTH);

        Runnable updateChange = () -> {
            boolean isCash = method.getSelectedItem() == PaymentMethod.CASH;
            cashFields.setVisible(isCash);
            if (!isCash) return;
            try {
                BigDecimal received = cash.getText().isBlank() ? BigDecimal.ZERO : readCash(cash);
                BigDecimal difference = received.subtract(order.getTotalPrice());
                change.setText(difference.signum() < 0 ? "Uang kurang: " + UIUtils.rupiah(difference.abs())
                        : "Kembalian: " + UIUtils.rupiah(difference));
            } catch (NumberFormatException e) { change.setText("Nominal tidak valid"); }
            payment.revalidate();
            payment.repaint();
        };
        method.addActionListener(e -> updateChange.run());
        onTextChange(cash, updateChange);
        updateChange.run();
        int answer = JOptionPane.showConfirmDialog(this, content, "Detail Pesanan dan Pembayaran",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer == JOptionPane.OK_OPTION) savePayment(order, (PaymentMethod) method.getSelectedItem(), cash);
    }

    private BigDecimal readCash(JTextField cash) {
        return new BigDecimal(cash.getText().trim().replace(".", "").replace(",", ""));
    }

    private void savePayment(Order order, PaymentMethod method, JTextField cash) {
        try {
            BigDecimal received = method == PaymentMethod.CASH ? readCash(cash) : null;
            if (received != null && received.compareTo(order.getTotalPrice()) < 0) {
                showMessage("Uang diterima masih kurang dari total pembayaran.");
                return;
            }
            UIUtils.runAsync(this, () -> orderService.recordPayment(order.getOrderId(), method, received),
                    payment -> {
                        String message = "Pembayaran berhasil dicatat.\nMetode: " + method.getLabel();
                        if (method == PaymentMethod.CASH) {
                            message += "\nUang diterima: " + UIUtils.rupiah(payment.getCashReceived())
                                    + "\nKembalian: " + UIUtils.rupiah(payment.getChangeAmount());
                        }
                        JOptionPane.showMessageDialog(this, message, "Pembayaran Berhasil", JOptionPane.INFORMATION_MESSAGE);
                        refreshData();
                        UIUtils.runAsync(this, () -> orderService.findOrder(order.getOrderId()), this::showDetailsDialog);
                    });
        } catch (NumberFormatException e) {
            showMessage("Masukkan nominal uang diterima yang valid.");
        }
    }

    private void printReceipt(Order order) {
        if (order.getPaymentStatus() != PaymentStatus.PAID) {
            JOptionPane.showMessageDialog(this, "Pesanan ini belum lunas. Buka Detail Pesanan untuk mencatat pembayaran.",
                    "Pesanan Belum Lunas", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        receiptPrinter.printReceipt(order);
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    private String shortNote(String note) {
        if (note == null || note.isBlank()) return "-";
        String text = note.trim();
        return text.length() <= 28 ? text : text.substring(0, 25) + "...";
    }
}