package com.quanan.model;

import java.time.LocalDateTime;

/** Đơn hàng đã lưu. */
public class Order {
    private long id;
    private String customerName;
    private String phone;
    private String address;
    private LocalDateTime createdAt;
    private long total;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
}
