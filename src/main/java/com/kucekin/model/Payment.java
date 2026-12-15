package com.kucekin.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment {
    private int paymentId;
    private int orderId;
    private BigDecimal amountPaid;
    private LocalDateTime paymentDate;
    private PaymentMethod paymentMethod;

    public Payment(int paymentId, int orderId, BigDecimal amountPaid,
                   LocalDateTime paymentDate, PaymentMethod paymentMethod) {
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.amountPaid = amountPaid;
        this.paymentDate = paymentDate;
        this.paymentMethod = paymentMethod;
    }
    public int getPaymentId() { return paymentId; }
    public int getOrderId() { return orderId; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
}
