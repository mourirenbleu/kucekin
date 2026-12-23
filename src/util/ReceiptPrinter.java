package util;

import exception.ValidationException;
import model.Order;
import model.OrderDetail;
import model.PaymentMethod;
import model.PricingUnit;
import javax.swing.JOptionPane;
import javax.swing.JTextArea;
import java.awt.Font;
import java.awt.Insets;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ReceiptPrinter implements ReceiptPrintable {
    static final int RECEIPT_WIDTH = 42;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    @Override
    public void printReceipt(Order order) {
        JTextArea area = new JTextArea(formatReceipt(order));
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        area.setEditable(false);
        area.setMargin(new Insets(12, 12, 12, 12));
        try {
            if (!area.print()) JOptionPane.showMessageDialog(null, "Proses cetak dibatalkan.");
        } catch (PrinterException e) {
            JOptionPane.showMessageDialog(null, "Gagal mencetak struk: " + e.getMessage(),
                    "Cetak Struk", JOptionPane.ERROR_MESSAGE);
        }
    }

    public String formatReceipt(Order order) {
        if (order == null) throw new ValidationException("Pesanan tidak ditemukan.");
        StringBuilder text = new StringBuilder();
        line(text, center("KUCEK.IN"));
        line(text, center("Layanan Laundry dan Perawatan"));
        line(text, separator());
        appendField(text, "Kode Pesanan", order.getOrderCode());
        appendField(text, "Tanggal", formatDate(order.getOrderDate()));
        appendField(text, "Pelanggan", order.getCustomerName());
        appendField(text, "Kasir", order.getStaffName());
        line(text, separator());

        List<OrderDetail> details = order.getDetails() == null ? List.of() : order.getDetails();
        if (details.isEmpty()) line(text, center("(Tidak ada detail layanan)"));
        for (OrderDetail detail : details) appendDetail(text, detail);

        line(text, separator());
        appendPayment(text, order);
        appendField(text, "Status Pesanan", order.getOrderStatus() == null ? "-" : order.getOrderStatus().getLabel());
        if (order.getNotes() != null && !order.getNotes().isBlank()) {
            appendField(text, "Catatan", order.getNotes());
        }
        line(text, "");
        line(text, center("Terima kasih telah menggunakan"));
        line(text, center("Kucek.in"));
        return text.toString();
    }

    private void appendDetail(StringBuilder out, OrderDetail detail) {
        BigDecimal quantity = zeroIfNull(detail.getQuantity());
        BigDecimal fee = zeroIfNull(detail.getAdditionalFeeSnapshot());
        appendWrapped(out, valueOrDash(detail.getServiceName()), "");
        appendWrapped(out, "  " + quantity.stripTrailingZeros().toPlainString() + " "
                + unitLabel(detail.getPricingUnit()) + " x " + UIUtils.rupiah(detail.getUnitPriceSnapshot()), "");
        if (fee.signum() != 0) appendAmount(out, "  Biaya tambahan", fee);

        BigDecimal expected = quantity.multiply(zeroIfNull(detail.getUnitPriceSnapshot())).add(fee)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal adjustment = zeroIfNull(detail.getSubtotal()).subtract(expected);
        if (adjustment.signum() != 0) appendAmount(out, "  Penyesuaian layanan", adjustment);
        appendAmount(out, "  Subtotal", detail.getSubtotal());
    }

    private void appendPayment(StringBuilder out, Order order) {
        appendAmount(out, "TOTAL", order.getTotalPrice());
        appendField(out, "Status Pembayaran", order.getPaymentStatus() == null ? "-" : order.getPaymentStatus().getLabel());
        appendField(out, "Metode Bayar", order.getPaymentMethod() == null ? "-" : order.getPaymentMethod().getLabel());
        if (order.getPaymentDate() != null) {
            appendField(out, "Waktu Bayar", formatDate(order.getPaymentDate()));
        }
        if (order.getPaymentMethod() == PaymentMethod.CASH && order.getCashReceived() != null) {
            appendAmount(out, "Uang diterima", order.getCashReceived());
            appendAmount(out, "Kembalian", order.getChangeAmount());
        }
    }

    private static String separator() { return "-".repeat(RECEIPT_WIDTH); }

    private static void line(StringBuilder out, String text) { out.append(text).append('\n'); }

    private static String center(String value) {
        String text = value.substring(0, Math.min(value.length(), RECEIPT_WIDTH));
        return " ".repeat((RECEIPT_WIDTH - text.length()) / 2) + text;
    }

    private static void appendField(StringBuilder out, String label, String value) {
        appendWrapped(out, label + " : " + valueOrDash(value), " ".repeat(label.length() + 3));
    }

    private static void appendAmount(StringBuilder out, String label, BigDecimal amount) {
        String value = UIUtils.rupiah(amount);
        int spaces = Math.max(1, RECEIPT_WIDTH - label.length() - value.length());
        line(out, label + " ".repeat(spaces) + value);
    }

    private static void appendWrapped(StringBuilder out, String value, String indent) {
        for (String text : wrap(value, RECEIPT_WIDTH, indent)) line(out, text);
    }

    static List<String> wrap(String value, int width, String continuationIndent) {
        List<String> lines = new ArrayList<>();
        String remaining = value == null ? "" : value.trim();
        String prefix = "";
        String indent = continuationIndent == null ? "" : continuationIndent;
        while (true) {
            int available = Math.max(1, width - prefix.length());
            if (remaining.length() <= available) {
                lines.add(prefix + remaining);
                return lines;
            }
            int split = remaining.lastIndexOf(' ', available);
            if (split <= 0) split = available;
            lines.add(prefix + remaining.substring(0, split).trim());
            remaining = remaining.substring(split).trim();
            prefix = indent;
        }
    }

    private static String unitLabel(String unit) {
        if (unit == null || unit.isBlank()) return "";
        try {
            return PricingUnit.valueOf(unit.trim()).getLabel();
        } catch (IllegalArgumentException e) {
            return unit.trim();
        }
    }

    private static String formatDate(LocalDateTime date) {
        return date == null ? "-" : date.format(DATE_TIME);
    }

    private static String valueOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}