package util;

import model.Order;

/** Contract for components that can print a customer order receipt. */
public interface ReceiptPrintable {
    void printReceipt(Order order);
}
