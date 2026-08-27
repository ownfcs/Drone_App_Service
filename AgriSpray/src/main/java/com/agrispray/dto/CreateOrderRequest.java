package com.agrispray.dto;

public class CreateOrderRequest {
    private String bookingId;
    private double amount;

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
}
