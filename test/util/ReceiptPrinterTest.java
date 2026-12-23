package util;

import model.Order;
import model.OrderDetail;
import model.OrderStatus;
import model.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ReceiptPrinterTest {
    @Test void receiptContainsOrderInformation() {
        Order order = new Order(1, "KCK-20261218-0001", 5, 2,
                LocalDateTime.of(2026, 12, 18, 10, 30), new BigDecimal("33000"),
                OrderStatus.RECEIVED, PaymentStatus.UNPAID);
        order.setCustomerName("Budi Santoso");
        order.setStaffName("Kasir Kucek.in");
        order.setNotes("Tolong pisahkan pakaian berwarna dan jangan gunakan pewangi yang terlalu kuat");
        order.setDetails(List.of(new OrderDetail(1, 1, 3, "Cuci Express", new BigDecimal("2"),
                new BigDecimal("12000"), new BigDecimal("3000"), new BigDecimal("33000"), "KG")));

        String receipt = new ReceiptPrinter().formatReceipt(order);

        assertTrue(receipt.contains("KCK-20261218-0001"));
        assertTrue(receipt.contains("Budi Santoso"));
        assertTrue(receipt.contains("Penyesuaian layanan"));
        assertTrue(receipt.contains("TOTAL"));
        assertTrue(receipt.contains("Belum Lunas"));
        for (String line : receipt.split("\\R")) {
            assertTrue(line.length() <= ReceiptPrinter.RECEIPT_WIDTH,
                    "Baris struk terlalu panjang: " + line);
        }
    }

    @Test void receiptHandlesEmptyData() {
        Order order = new Order(1, null, 5, 2, null, BigDecimal.ZERO,
                OrderStatus.RECEIVED, PaymentStatus.UNPAID);
        String receipt = new ReceiptPrinter().formatReceipt(order);
        assertTrue(receipt.contains("Kode Pesanan : -"));
        assertTrue(receipt.contains("(Tidak ada detail layanan)"));
    }
}