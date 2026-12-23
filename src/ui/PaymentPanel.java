package ui;

import model.*;
import service.OrderService;
import util.ReceiptPrinter;
import util.UIUtils;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class PaymentPanel extends JPanel {
    private final OrderService orderService = new OrderService();
    private final ReceiptPrinter receiptPrinter = new ReceiptPrinter();
    private final JComboBox<PaymentMethod> methodCombo = new JComboBox<>(PaymentMethod.values());
    private final JTextField cashField = new JTextField(12);
    private final JLabel changeLabel = new JLabel("Kembalian: Rp 0");
    private final JTextField searchField = new JTextField(16);
    private final JCheckBox showAll = new JCheckBox("Tampilkan semua pesanan");
    private final JButton payButton = UIUtils.button("Bayar Pesanan Terpilih");
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Kode Pesanan", "Pelanggan", "Telepon", "Tanggal", "Total", "Status", "Pembayaran"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private List<Order> displayedOrders = List.of();
    private int refreshVersion;

    public PaymentPanel() {
        super(new BorderLayout(0, 16));
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24, 26, 24, 26));
        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);
        connectEvents();
        updateCashControls();
        refreshData();
    }

    private JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private JPanel buildHeader() {
        JPanel header = panel(new GridLayout(2, 1));
        header.add(UIUtils.heading("Pembayaran"));
        JLabel sub = new JLabel("Daftar pesanan belum lunas, input uang diterima, dan cetak struk.");
        sub.setForeground(UIUtils.MUTED);
        header.add(sub);
        return header;
    }

    private JPanel buildContent() {
        JPanel content = panel(new BorderLayout(0, 12));
        JPanel tools = panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        UIUtils.styleInput(searchField);
        tools.add(new JLabel("Cari kode/nama/telepon:"));
        tools.add(searchField);
        tools.add(showAll);
        UIUtils.styleTable(table);
        table.setRowSorter(sorter);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        JPanel bottom = panel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        UIUtils.styleInput(cashField);
        for (Component component : new Component[]{new JLabel("Metode:"), methodCombo,
                new JLabel("Uang diterima (Rp):"), cashField, changeLabel, payButton}) {
            bottom.add(component);
        }
        content.add(tools, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        return content;
    }

    private void connectEvents() {
        methodCombo.addActionListener(e -> updateCashControls());
        onTextChange(cashField, this::updateChangePreview);
        onTextChange(searchField, this::applySearch);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateChangePreview();
        });
        showAll.addActionListener(e -> refreshData());
        payButton.addActionListener(e -> paySelected());
    }

    private void onTextChange(JTextField field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { action.run(); }
            @Override public void removeUpdate(DocumentEvent e) { action.run(); }
            @Override public void changedUpdate(DocumentEvent e) { action.run(); }
        });
    }

    public void refreshData() {
        boolean includePaid = showAll.isSelected();
        int request = ++refreshVersion;
        model.setRowCount(0);
        displayedOrders = List.of();
        UIUtils.runAsync(this, () -> includePaid ? orderService.listOrders() : orderService.listUnpaidOrders(),
                orders -> {
                    if (request != refreshVersion) return;
                    displayedOrders = orders;
                    for (Order o : orders) {
                        model.addRow(new Object[]{o.getOrderId(), o.getOrderCode(), o.getCustomerName(),
                                o.getCustomerPhone(), o.getOrderDate().toString().replace('T', ' '),
                                UIUtils.rupiah(o.getTotalPrice()), o.getOrderStatus().getLabel(),
                                o.getPaymentStatus().getLabel()});
                    }
                    applySearch();
                    updateChangePreview();
                });
    }

    private void applySearch() {
        String query = searchField.getText().trim();
        sorter.setRowFilter(query.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(query), 1, 2, 3));
    }

    private Order selectedOrder() {
        int row = table.getSelectedRow();
        return row < 0 ? null : displayedOrders.get(table.convertRowIndexToModel(row));
    }

    private void updateCashControls() {
        boolean cash = methodCombo.getSelectedItem() == PaymentMethod.CASH;
        cashField.setEnabled(cash);
        if (!cash) {
            cashField.setText("");
            changeLabel.setText("Kembalian: Rp 0");
        } else updateChangePreview();
    }

    private BigDecimal readCash() {
        return new BigDecimal(cashField.getText().trim().replace(".", "").replace(",", ""));
    }

    private void updateChangePreview() {
        if (methodCombo.getSelectedItem() != PaymentMethod.CASH) return;
        Order order = selectedOrder();
        if (order == null) {
            changeLabel.setText("Kembalian: -");
            return;
        }
        try {
            BigDecimal cash = cashField.getText().isBlank() ? BigDecimal.ZERO : readCash();
            BigDecimal change = cash.subtract(order.getTotalPrice());
            changeLabel.setText(change.signum() < 0 ? "Uang kurang: " + UIUtils.rupiah(change.abs())
                    : "Kembalian: " + UIUtils.rupiah(change));
        } catch (NumberFormatException ex) {
            changeLabel.setText("Nominal tidak valid");
        }
    }

    private void paySelected() {
        Order order = selectedOrder();
        if (order == null) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu.");
            return;
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            JOptionPane.showMessageDialog(this, "Pesanan sudah lunas.");
            return;
        }
        PaymentMethod method = (PaymentMethod) methodCombo.getSelectedItem();
        try {
            BigDecimal cash = method == PaymentMethod.CASH ? readCash() : null;
            payButton.setEnabled(false);
            UIUtils.runAsync(this, () -> orderService.recordPayment(order.getOrderId(), method, cash),
                    this::paymentSuccess, error -> {
                        payButton.setEnabled(true);
                        UIUtils.error(this, error);
                    });
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Masukkan nominal uang diterima yang valid.");
        }
    }

    private void paymentSuccess(Payment payment) {
        String message = "Pembayaran berhasil dicatat.";
        if (payment.getChangeAmount() != null) {
            message += "\nKembalian: " + UIUtils.rupiah(payment.getChangeAmount());
        }
        JOptionPane.showMessageDialog(this, message);
        int answer = JOptionPane.showConfirmDialog(this, "Cetak struk sekarang?",
                "Pembayaran Berhasil", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            UIUtils.runAsync(this, () -> orderService.findOrder(payment.getOrderId()), order -> {
                order.setPaymentMethod(payment.getPaymentMethod());
                order.setCashReceived(payment.getCashReceived());
                order.setChangeAmount(payment.getChangeAmount());
                receiptPrinter.printReceipt(order);
            });
        }
        cashField.setText("");
        refreshData();
        payButton.setEnabled(true);
    }
}