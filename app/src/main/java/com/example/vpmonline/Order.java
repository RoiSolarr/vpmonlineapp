package com.example.vpmonline;

import java.util.List;

public class Order {
    private String orderId;
    private String userId;
    private String name;
    private String orderType;
    private String address;
    private String paymentMethod;
    private Double price;
    private double shippingFee;
    private double downPayment;
    private double remainingBalance;

    private long readyAt;
    private long deliveredAt;
    private String date;
    private String status;
    private Long timestamp;
    private String estimatedTime;
    private String orderStatus;
    private List<CartItem> products;

    // Required empty constructor for Firebase
    public Order() {}

    // Getters
    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public String getname() { return name; }
    public String getOrderType() { return orderType; }
    public String getAddress() { return address; }
    public String getPaymentMethod() { return paymentMethod; }
    public Double getPrice() { return price; }
    public double getShippingFee() { return shippingFee; }
    public double getDownPayment() {
        return downPayment;
    }
    public double getRemainingBalance() {
        return remainingBalance;
    }
    public long getReadyAt() {return readyAt; }
    public long getDeliveredAt() { return deliveredAt; }
    public String getDate() { return date; }
    public String getStatus() { return status; }
    public Long getTimestamp() { return timestamp; }
    public String getEstimatedTime() { return estimatedTime; }
    public String getOrderStatus() { return orderStatus; }
    public List<CartItem> getProducts() { return products; }

    // Setters
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public void setUserId(String userId) { this.userId = userId; }
    public void setname(String name) { this.name = name; }
    public void setOrderType(String orderType) { this.orderType = orderType; }
    public void setAddress(String address) { this.address = address; }
    public void setDownPayment(double downPayment) {
        this.downPayment = downPayment;
    }
    public void setRemainingBalance(double remainingBalance) {
        this.remainingBalance = remainingBalance;
    }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public void setPrice(Double price) { this.price = price; }
    public void setShippingFee(double shippingFee) { this.shippingFee = shippingFee; }
    public void setReadyAt(long readyAt) { this.readyAt = readyAt; }
    public void setDeliveredAt(long deliveredAt) { this.deliveredAt = deliveredAt; }
    public void setDate(String date) { this.date = date; }
    public void setStatus(String status) { this.status = status; }
    public void setTimestamp(Long timestamp) { this.timestamp = timestamp; }
    public void setEstimatedTime(String estimatedTime) { this.estimatedTime = estimatedTime; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
    public void setProducts(List<CartItem> products) { this.products = products; }
}
