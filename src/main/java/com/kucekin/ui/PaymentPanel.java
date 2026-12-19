package com.kucekin.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import com.kucekin.model.Order;
import com.kucekin.model.PaymentMethod;
import com.kucekin.service.OrderService;
import com.kucekin.util.UIUtils;

public class PaymentPanel extends JPanel {
    private final OrderService orderService = new OrderService();
    private final JComboBox<PaymentMethod> methodCombo = new JComboBox<>(PaymentMethod.values());
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] { "ID", "Kode Pesanan", "Pelanggan", "Tanggal", "Total", "Status", "Pembayaran" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public PaymentPanel() {
        super(new BorderLayout(0, 16));
        setBackground(UIUtils.BACKGROUND);
        setBorder(new EmptyBorder(24, 26, 24, 26));

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        header.add(UIUtils.heading("Pembayaran"));

        JLabel sub = new JLabel("Catat pembayaran pesanan dan lihat transaksi yang telah dibayar.");
        sub.setForeground(UIUtils.MUTED);
        header.add(sub);
        add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        UIUtils.styleTable(table);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UIUtils.BORDER));
        center.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bottom.setOpaque(false);
        bottom.add(new JLabel("Metode:"));
        bottom.add(methodCombo);

        JButton pay = UIUtils.button("Bayar Pesanan Terpilih");
        bottom.add(pay);
        center.add(bottom, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);
        pay.addActionListener(e -> paySelected());
        refreshData();
    }

    public void refreshData() {
        UIUtils.runAsync(this, orderService::listOrders, orders -> {
            model.setRowCount(0);
            for (Order o : orders)
                model.addRow(new Object[] { 
                        o.getOrderId(), 
                        o.getOrderCode(), 
                        o.getCustomerName(),
                        o.getOrderDate().toString().replace('T', ' '), 
                        UIUtils.rupiah(o.getTotalPrice()),
                        o.getOrderStatus().getLabel(), 
                        o.getPaymentStatus().getLabel() });
        });
    }

    private void paySelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih pesanan terlebih dahulu.");
            return;
        }
        int id = (int) model.getValueAt(table.convertRowIndexToModel(row), 0);
        String status = String.valueOf(model.getValueAt(table.convertRowIndexToModel(row), 6));
        if ("Lunas".equals(status)) {
            JOptionPane.showMessageDialog(this, "Pesanan ini sudah lunas.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Catat pembayaran lunas untuk pesanan ini?",
                "Konfirmasi Pembayaran", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION)
            return;
        PaymentMethod method = (PaymentMethod) methodCombo.getSelectedItem();
        UIUtils.runAsync(this, () -> orderService.recordPayment(id, method),
                payment -> {
                    JOptionPane.showMessageDialog(this, "Pembayaran berhasil dicatat.");
                    refreshData();
                });
    }
}
