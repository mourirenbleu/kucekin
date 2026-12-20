package com.kucekin.util;

import com.kucekin.exception.ValidationException;
import com.kucekin.model.Order;
import com.kucekin.model.OrderDetail;
import com.kucekin.model.PricingUnit;

import javax.swing.JOptionPane;
import javax.swing.JTextArea;
import java.awt.Font;
import java.awt.Insets;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Formats and prints customer receipts. {@link #formatReceipt(Order)} is pure
 * text generation, so receipt content can be unit-tested without a printer.
 */
public class ReceiptPrinter implements ReceiptPrintable {
    static final int RECEIPT_WIDTH = 42;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    @Override public void printReceipt(Order order) {
        JTextArea area = new JTextArea(formatReceipt(order));
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        area.setEditable(false);
        area.setMargin(new Insets(12, 12, 12, 12));
        try {
            boolean printed = area.print();
            if (!printed) JOptionPane.showMessageDialog(null, "Proses cetak dibatalkan.");
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(null, "Gagal mencetak struk: " + e.getMessage(),
                    "Cetak Struk", JOptionPane.ERROR_MESSAGE);
        }
    }

    public String formatReceipt(Order order) {
        if (order == null) throw new ValidationException("Pesanan tidak ditemukan.");
        StringBuilder text = new StringBuilder();
        text.append(center("KUCEK.IN")).append('\n');
        text.append(center("Layanan Laundry dan Perawatan")).append('\n');
        text.append(separator()).append('\n');
        appendField(text, "Kode Pesanan", valueOrDash(order.getOrderCode()));
        appendField(text, "Tanggal", order.getOrderDate() == null ? "-" : order.getOrderDate().format(DATE_TIME));
        appendField(text, "Pelanggan", valueOrDash(order.getCustomerName()));
        appendField(text, "Kasir", valueOrDash(order.getStaffName()));
        text.append(separator()).append('\n');

        List<OrderDetail> details = order.getDetails() == null ? List.of() : order.getDetails();
        if (details.isEmpty()) {
            text.append(center("(Tidak ada detail layanan)")).append('\n');
        }
        for (OrderDetail detail : details) {
            appendWrapped(text, valueOrDash(detail.getServiceName()), "");
            String quantity = detail.getQuantity() == null ? "0"
                    : detail.getQuantity().stripTrailingZeros().toPlainString();
            appendWrapped(text, "  " + quantity + " " + unitLabel(detail.getPricingUnit())
                    + " x " + rupiah(detail.getUnitPriceSnapshot()), "");
            BigDecimal fee = zeroIfNull(detail.getAdditionalFeeSnapshot());
            if (fee.signum() != 0) appendAmount(text, "  Biaya tambahan", fee);
            // Pricing rules (minimum quantity, express surcharge, dry-cleaning
            // handling) can make the subtotal differ from qty x price + fee.
            // Show that difference explicitly so the receipt arithmetic adds up.
            BigDecimal simpleTotal = zeroIfNull(detail.getQuantity())
                    .multiply(zeroIfNull(detail.getUnitPriceSnapshot())).add(fee);
            BigDecimal adjustment = zeroIfNull(detail.getSubtotal()).subtract(simpleTotal);
            if (adjustment.signum() != 0) appendAmount(text, "  Penyesuaian layanan", adjustment);
            appendAmount(text, "  Subtotal", detail.getSubtotal());
        }

        text.append(separator()).append('\n');
        appendAmount(text, "TOTAL", order.getTotalPrice());
        appendField(text, "Status Pembayaran", order.getPaymentStatus() == null ? "-" : order.getPaymentStatus().getLabel());
        appendField(text, "Metode Bayar", order.getPaymentMethod() == null ? "-" : order.getPaymentMethod().getLabel());
        if (order.getPaymentDate() != null) {
            appendField(text, "Waktu Bayar", order.getPaymentDate().format(DATE_TIME));
        }
        if (order.getPaymentMethod() == com.kucekin.model.PaymentMethod.CASH
                && order.getCashReceived() != null) {
            appendAmount(text, "Uang diterima", order.getCashReceived());
            appendAmount(text, "Kembalian", order.getChangeAmount());
        }
        appendField(text, "Status Pesanan", order.getOrderStatus() == null ? "-" : order.getOrderStatus().getLabel());
        if (order.getNotes() != null && !order.getNotes().isBlank()) {
            appendField(text, "Catatan", order.getNotes().trim());
        }
        text.append('\n');
        text.append(center("Terima kasih telah menggunakan")).append('\n');
        text.append(center("Kucek.in")).append('\n');
        return text.toString();
    }

    private static String separator() { return "-".repeat(RECEIPT_WIDTH); }

    private static String center(String value) {
        String text = value.length() > RECEIPT_WIDTH ? value.substring(0, RECEIPT_WIDTH) : value;
        int left = (RECEIPT_WIDTH - text.length()) / 2;
        return " ".repeat(left) + text;
    }

    private static void appendField(StringBuilder out, String label, String value) {
        appendWrapped(out, label + " : " + value, " ".repeat(label.length() + 3));
    }

    private static void appendAmount(StringBuilder out, String label, BigDecimal amount) {
        String value = rupiah(amount);
        int spaces = Math.max(1, RECEIPT_WIDTH - label.length() - value.length());
        out.append(label).append(" ".repeat(spaces)).append(value).append('\n');
    }

    private static void appendWrapped(StringBuilder out, String value, String continuationIndent) {
        for (String line : wrap(value, RECEIPT_WIDTH, continuationIndent)) {
            out.append(line).append('\n');
        }
    }

    static List<String> wrap(String value, int width, String continuationIndent) {
        List<String> lines = new ArrayList<>();
        String indent = continuationIndent == null ? "" : continuationIndent;
        String remaining = value == null ? "" : value.trim();
        boolean first = true;
        while (true) {
            String prefix = first ? "" : indent;
            int available = Math.max(1, width - prefix.length());
            if (remaining.length() <= available) {
                lines.add(prefix + remaining);
                return lines;
            }
            int split = remaining.lastIndexOf(' ', available);
            if (split <= 0) split = available;
            lines.add(prefix + remaining.substring(0, split).trim());
            remaining = remaining.substring(split).trim();
            first = false;
        }
    }

    private static String unitLabel(String pricingUnit) {
        if (pricingUnit == null || pricingUnit.isBlank()) return "";
        try {
            return PricingUnit.valueOf(pricingUnit.trim()).getLabel();
        } catch (IllegalArgumentException e) {
            return pricingUnit.trim();
        }
    }

    private static String valueOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String rupiah(BigDecimal value) {
        NumberFormat format = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("id-ID"));
        format.setMaximumFractionDigits(0);
        return format.format(zeroIfNull(value));
    }
}
