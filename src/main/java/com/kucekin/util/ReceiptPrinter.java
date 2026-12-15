package com.kucekin.util;

import com.kucekin.model.Order;
import com.kucekin.model.OrderDetail;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class ReceiptPrinter implements Printable {
    @Override public void printReceipt(Order order) {
        StringBuilder text = new StringBuilder();
        text.append("                 KUCEK.IN\n");
        text.append("        Layanan Laundry dan Perawatan\n");
        text.append("---------------------------------------------\n");
        text.append("Kode Pesanan : ").append(order.getOrderCode()).append('\n');
        text.append("Tanggal      : ").append(order.getOrderDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))).append('\n');
        text.append("Pelanggan    : ").append(order.getCustomerName()).append('\n');
        text.append("Kasir        : ").append(order.getStaffName()).append('\n');
        text.append("---------------------------------------------\n");
        for (OrderDetail d : order.getDetails()) {
            text.append(d.getServiceName()).append('\n');
            text.append("  ").append(d.getQuantity().stripTrailingZeros().toPlainString()).append(' ')
                    .append(d.getPricingUnit()).append(" x ").append(rupiah(d.getUnitPriceSnapshot())).append('\n');
            text.append("  Subtotal: ").append(rupiah(d.getSubtotal())).append('\n');
        }
        text.append("---------------------------------------------\n");
        text.append("TOTAL        : ").append(rupiah(order.getTotalPrice())).append('\n');
        text.append("Pembayaran   : ").append(order.getPaymentStatus().getLabel()).append('\n');
        text.append("Status       : ").append(order.getOrderStatus().getLabel()).append('\n');
        if (order.getNotes() != null && !order.getNotes().isBlank()) text.append("Catatan      : ").append(order.getNotes()).append('\n');
        text.append("\n       Terima kasih telah menggunakan\n");
        text.append("                 Kucek.in\n");

        JTextArea area = new JTextArea(text.toString()); area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        area.setEditable(false); area.setMargin(new Insets(12, 12, 12, 12));
        try {
            boolean printed = area.print();
            if (!printed) JOptionPane.showMessageDialog(null, "Proses cetak dibatalkan.");
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(null, "Gagal mencetak struk: " + e.getMessage(), "Cetak Struk", JOptionPane.ERROR_MESSAGE);
        }
    }
    private String rupiah(java.math.BigDecimal value) {
        NumberFormat f=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID")); f.setMaximumFractionDigits(0); return f.format(value);
    }
}
