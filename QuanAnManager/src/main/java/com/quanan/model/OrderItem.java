package com.quanan.model;

/** Một dòng món trong đơn hàng / giỏ hàng. */
public class OrderItem {
    private long id;
    private long orderId;
    private int productId;
    private String productName;
    private int quantity;
    private long unitPrice;
    private long subtotal;

    /** Tính lại thành tiền = số lượng x đơn giá. */
    public void recalc() {
        this.subtotal = quantity * unitPrice;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getOrderId() { return orderId; }
    public void setOrderId(long orderId) { this.orderId = orderId; }
    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public long getUnitPrice() { return unitPrice; }
    public void setUnitPrice(long unitPrice) { this.unitPrice = unitPrice; }
    public long getSubtotal() { return subtotal; }
    public void setSubtotal(long subtotal) { this.subtotal = subtotal; }
}
