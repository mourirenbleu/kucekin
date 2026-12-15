package com.kucekin.model;

import java.math.BigDecimal;

public class OrderDetail {
    private int orderDetailId;
    private int orderId;
    private int serviceId;
    private String serviceName;
    private BigDecimal quantity;
    private BigDecimal unitPriceSnapshot;
    private BigDecimal additionalFeeSnapshot;
    private BigDecimal subtotal;
    private String pricingUnit;

    public OrderDetail(int orderDetailId, int orderId, int serviceId, String serviceName,
                       BigDecimal quantity, BigDecimal unitPriceSnapshot,
                       BigDecimal additionalFeeSnapshot, BigDecimal subtotal, String pricingUnit) {
        this.orderDetailId = orderDetailId;
        this.orderId = orderId;
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.quantity = quantity;
        this.unitPriceSnapshot = unitPriceSnapshot;
        this.additionalFeeSnapshot = additionalFeeSnapshot;
        this.subtotal = subtotal;
        this.pricingUnit = pricingUnit;
    }
    public int getOrderDetailId() { return orderDetailId; }
    public int getOrderId() { return orderId; }
    public int getServiceId() { return serviceId; }
    public String getServiceName() { return serviceName; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getUnitPriceSnapshot() { return unitPriceSnapshot; }
    public BigDecimal getAdditionalFeeSnapshot() { return additionalFeeSnapshot; }
    public BigDecimal getSubtotal() { return subtotal; }
    public String getPricingUnit() { return pricingUnit; }
}
