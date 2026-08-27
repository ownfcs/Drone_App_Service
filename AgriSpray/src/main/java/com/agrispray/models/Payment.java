package com.agrispray.models;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @Column(name = "payment_id")
    private String paymentId;

    @Column(name = "booking_id")
    private String bookingId;

    @Column(name = "farmer_id")
    private String farmerId;

    @Column(name = "dsp_name")
    private String dspName;

    private Double amount;
    private String method;
    private String status;

    @Column(name = "razorpay_id")
    private String razorpayId;

    @Column(name = "crop_type")
    private String cropType;

    private String acres;

    @Column(name = "farmer_name")
    private String farmerName;

    @Column(name = "farmer_phone")
    private String farmerPhone;

    private String village;
    private String district;
    private String state;

    // Stored as a real timestamp column (readable in pgAdmin etc.) but exposed
    // to the API as epoch millis, same as before, so the Android apps and
    // PaymentController need no changes.
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // Settlement between the company and the DSP for this transaction's
    // commission split. For "Online" payments the company holds the money
    // and owes the DSP their share; for "Cash" payments the DSP holds the
    // money and owes the company its commission. PENDING until someone
    // marks it settled from the admin dashboard.
    @Column(name = "settlement_status")
    private String settlementStatus = "PENDING";

    @Column(name = "settled_at")
    private LocalDateTime settledAt;

    public Payment() {}

    // Getters and Setters
    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }

    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = farmerId; }

    public String getDspName() { return dspName; }
    public void setDspName(String dspName) { this.dspName = dspName; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRazorpayId() { return razorpayId; }
    public void setRazorpayId(String razorpayId) { this.razorpayId = razorpayId; }

    public String getCropType() { return cropType; }
    public void setCropType(String cropType) { this.cropType = cropType; }

    public String getAcres() { return acres; }
    public void setAcres(String acres) { this.acres = acres; }

    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String farmerName) { this.farmerName = farmerName; }

    public String getFarmerPhone() { return farmerPhone; }
    public void setFarmerPhone(String farmerPhone) { this.farmerPhone = farmerPhone; }

    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public Long getCreatedAt() {
        return createdAt == null ? null : createdAt.toInstant(ZoneOffset.UTC).toEpochMilli();
    }
    public void setCreatedAt(Long createdAtMillis) {
        this.createdAt = createdAtMillis == null ? null
                : LocalDateTime.ofInstant(Instant.ofEpochMilli(createdAtMillis), ZoneOffset.UTC);
    }

    public String getSettlementStatus() { return settlementStatus; }
    public void setSettlementStatus(String settlementStatus) { this.settlementStatus = settlementStatus; }

    public Long getSettledAt() {
        return settledAt == null ? null : settledAt.toInstant(ZoneOffset.UTC).toEpochMilli();
    }
    public void setSettledAt(Long settledAtMillis) {
        this.settledAt = settledAtMillis == null ? null
                : LocalDateTime.ofInstant(Instant.ofEpochMilli(settledAtMillis), ZoneOffset.UTC);
    }
}
