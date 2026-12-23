package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment {
    private final int paymentId;
    private final int orderId;
    private final BigDecimal amountPaid;
    private final LocalDateTime paymentDate;
    private final PaymentMethod paymentMethod;

    private BigDecimal cashReceived;
    private BigDecimal changeAmount;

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

    public BigDecimal getCashReceived() { return cashReceived; }
    public void setCashReceived(BigDecimal cashReceived) { this.cashReceived = cashReceived; }
    public BigDecimal getChangeAmount() { return changeAmount; }
    public void setChangeAmount(BigDecimal changeAmount) { this.changeAmount = changeAmount; }
}