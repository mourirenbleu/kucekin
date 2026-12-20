package com.kucekin.ui;

import com.kucekin.model.*;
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
import java.math.BigDecimal;
import java.util.regex.Pattern;

public class PaymentPanel extends JPanel {
    private final OrderService orderService = new OrderService();
    private final JComboBox<PaymentMethod> methodCombo = new JComboBox<>(PaymentMethod.values());
    private final JTextField cashField = new JTextField(12);
    private final JLabel changeLabel = new JLabel("Kembalian: Rp 0");
    private final JTextField searchField = new JTextField(16);
    private final JCheckBox showAll = new JCheckBox("Tampilkan semua pesanan");
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Kode Pesanan", "Pelanggan", "Telepon", "Tanggal", "Total", "Status", "Pembayaran"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);

    public PaymentPanel() {
        super(new BorderLayout(0, 16));
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24, 26, 24, 26));
        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.add(UIUtils.heading("Pembayaran"));
        JLabel sub = new JLabel("Daftar pesanan belum lunas, input uang diterima, dan cetak struk.");
        sub.setForeground(UIUtils.MUTED);
        header.add(sub);
        add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        UIUtils.styleTable(table);
        table.setRowSorter(sorter);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        tools.setOpaque(false);
        tools.add(new JLabel("Cari kode/nama/telepon:"));
        UIUtils.styleInput(searchField);
        tools.add(searchField);
        tools.add(showAll);
        center.add(tools, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        center.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottom.setOpaque(false);
        bottom.add(new JLabel("Metode:"));
        bottom.add(methodCombo);
        bottom.add(new JLabel("Uang diterima (Rp):"));
        UIUtils.styleInput(cashField);
        bottom.add(cashField);
        bottom.add(changeLabel);
        JButton pay = UIUtils.button("Bayar Pesanan Terpilih");
        bottom.add(pay);
        center.add(bottom, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        methodCombo.addActionListener(e -> updateCashControls());
        cashField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateChangePreview(); }
            public void removeUpdate(DocumentEvent e) { updateChangePreview(); }
            public void changedUpdate(DocumentEvent e) { updateChangePreview(); }
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applySearch(); }
            public void removeUpdate(DocumentEvent e) { applySearch(); }
            public void changedUpdate(DocumentEvent e) { applySearch(); }
        });
        showAll.addActionListener(e -> refreshData());
        pay.addActionListener(e -> paySelected());
        updateCashControls();
        refreshData();
    }

    public void refreshData() {
        UIUtils.runAsync(this,
                () -> showAll.isSelected() ? orderService.listOrders() : orderService.listUnpaidOrders(),
                orders -> {
                    model.setRowCount(0);
                    for (Order o : orders) {
                        model.addRow(new Object[]{o.getOrderId(), o.getOrderCode(), o.getCustomerName(),
                                o.getCustomerPhone(), o.getOrderDate().toString().replace('T', ' '),
                                UIUtils.rupiah(o.getTotalPrice()), o.getOrderStatus().getLabel(),
                                o.getPaymentStatus().getLabel()});
                    }
                    applySearch();
                });
    }

    private void applySearch() {
        String q = searchField.getText().trim();
        sorter.setRowFilter(q.isEmpty() ? null
                : RowFilter.regexFilter("(?i)" + Pattern.quote(q), 1, 2, 3));
    }

    private int selectedOrderId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu.");
            return -1;
        }
        return (int) model.getValueAt(table.convertRowIndexToModel(row), 0);
    }

    private void updateCashControls() {
        boolean cash = methodCombo.getSelectedItem() == PaymentMethod.CASH;
        cashField.setEnabled(cash);
        if (!cash) {
            cashField.setText("");
            changeLabel.setText("Kembalian: Rp 0");
        } else {
            updateChangePreview();
        }
    }

    private void updateChangePreview() {
        if (methodCombo.getSelectedItem() != PaymentMethod.CASH) return;
        try {
            int row = table.getSelectedRow();
            if (row < 0) { changeLabel.setText("Kembalian: -"); return; }
            int modelRow = table.convertRowIndexToModel(row);
            int id = (int) model.getValueAt(modelRow, 0);
            String raw = cashField.getText().trim().replace(".", "").replace(",", "");
            BigDecimal tendered = raw.isEmpty() ? BigDecimal.ZERO : new BigDecimal(raw);
            // Total is read from the formatted value only for preview; final validation is in OrderService.
            String totalText = String.valueOf(model.getValueAt(modelRow, 5)).replaceAll("[^0-9]", "");
            BigDecimal total = totalText.isEmpty() ? BigDecimal.ZERO : new BigDecimal(totalText);
            BigDecimal change = tendered.subtract(total);
            changeLabel.setText(change.signum() < 0 ? "Uang kurang: " + UIUtils.rupiah(change.abs())
                    : "Kembalian: " + UIUtils.rupiah(change));
        } catch (NumberFormatException ex) {
            changeLabel.setText("Nominal tidak valid");
        }
    }

    private void paySelected() {
        int id = selectedOrderId();
        if (id < 0) return;
        PaymentMethod method = (PaymentMethod) methodCombo.getSelectedItem();
        BigDecimal tendered = null;
        if (method == PaymentMethod.CASH) {
            try {
                String raw = cashField.getText().trim().replace(".", "").replace(",", "");
                if (raw.isEmpty()) throw new NumberFormatException();
                tendered = new BigDecimal(raw);
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Masukkan nominal uang diterima yang valid.");
                return;
            }
        }
        BigDecimal finalTendered = tendered;
        UIUtils.runAsync(this, () -> orderService.recordPayment(id, method, finalTendered), payment -> {
            JOptionPane.showMessageDialog(this, "Pembayaran berhasil dicatat."
                    + (payment.getChangeAmount() != null
                    ? "\nKembalian: " + UIUtils.rupiah(payment.getChangeAmount()) : ""));
            int print = JOptionPane.showConfirmDialog(this, "Cetak struk sekarang?",
                    "Pembayaran Berhasil", JOptionPane.YES_NO_OPTION);
            if (print == JOptionPane.YES_OPTION) {
                UIUtils.runAsync(this, () -> orderService.findOrder(id), order -> {
                    order.setPaymentMethod(payment.getPaymentMethod());
                    order.setCashReceived(payment.getCashReceived());
                    order.setChangeAmount(payment.getChangeAmount());
                    new ReceiptPrinter().printReceipt(order);
                });
            }
            cashField.setText("");
            refreshData();
        });
    }
}
