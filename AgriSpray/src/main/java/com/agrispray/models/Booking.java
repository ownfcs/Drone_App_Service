package com.agrispray.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @Column(name = "booking_id")
    @JsonProperty("bookingId")
    private String bookingId;

    @Column(name = "farmer_id")
    @JsonProperty("farmerId")
    private String farmerId;

    @Column(name = "farmer_name")
    @JsonProperty("farmerName")
    private String farmerName;

    @Column(name = "farmer_phone")
    @JsonProperty("farmerPhone")
    private String farmerPhone;

    @Column(name = "dsp_id")
    @JsonProperty("dspId")
    private String dspId;

    @Column(name = "dsp_name")
    @JsonProperty("dspName")
    private String dspName;

    @Column(name = "farm_id")
    @JsonProperty("farmId")
    private String farmId;

    @Column(name = "farm_name")
    @JsonProperty("farmName")
    private String farmName;

    @Column(name = "crop_type")
    @JsonProperty("cropType")
    private String cropType;

    private Double acres;
    private Double estimate;

    @Column(name = "booking_date")
    @JsonProperty("bookingDate")
    private LocalDate bookingDate;

    @Column(name = "time_slot")
    @JsonProperty("timeSlot")
    private String timeSlot;

    private String date; // Fallback for display
    private String chemical;
    private String status;

    @Column(name = "payment_status")
    @JsonProperty("paymentStatus")
    private String paymentStatus;

    @Column(name = "payment_method")
    @JsonProperty("paymentMethod")
    private String paymentMethod;

    @Column(name = "farmer_address")
    @JsonProperty("farmerAddress")
    private String farmerAddress;

    @Column(name = "farm_latitude")
    @JsonProperty("farmLatitude")
    private Double farmLatitude;

    @Column(name = "farm_longitude")
    @JsonProperty("farmLongitude")
    private Double farmLongitude;

    @Column(name = "location_type")
    @JsonProperty("locationType")
    private String locationType;

    @Column(name = "photo_url")
    @JsonProperty("photoUrl")
    private String photoUrl;

    @Column(name = "created_at")
    @JsonProperty("createdAt")
    private String createdAt;

    // --- GETTERS AND SETTERS ---
    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }
    public String getFarmerId() { return farmerId; }
    public void setFarmerId(String farmerId) { this.farmerId = farmerId; }
    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String farmerName) { this.farmerName = farmerName; }
    public String getFarmerPhone() { return farmerPhone; }
    public void setFarmerPhone(String farmerPhone) { this.farmerPhone = farmerPhone; }
    public String getDspId() { return dspId; }
    public void setDspId(String dspId) { this.dspId = dspId; }
    public String getDspName() { return dspName; }
    public void setDspName(String dspName) { this.dspName = dspName; }
    public String getFarmId() { return farmId; }
    public void setFarmId(String farmId) { this.farmId = farmId; }
    public String getFarmName() { return farmName; }
    public void setFarmName(String farmName) { this.farmName = farmName; }
    public String getCropType() { return cropType; }
    public void setCropType(String cropType) { this.cropType = cropType; }
    public Double getAcres() { return acres; }
    public void setAcres(Double acres) { this.acres = acres; }
    public Double getEstimate() { return estimate; }
    public void setEstimate(Double estimate) { this.estimate = estimate; }
    public LocalDate getBookingDate() { return bookingDate; }
    public void setBookingDate(LocalDate bookingDate) { this.bookingDate = bookingDate; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }
    public String getChemical() { return chemical; }
    public void setChemical(String chemical) { this.chemical = chemical; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getFarmerAddress() { return farmerAddress; }
    public void setFarmerAddress(String farmerAddress) { this.farmerAddress = farmerAddress; }
    public Double getFarmLatitude() { return farmLatitude; }
    public void setFarmLatitude(Double farmLatitude) { this.farmLatitude = farmLatitude; }
    public Double getFarmLongitude() { return farmLongitude; }
    public void setFarmLongitude(Double farmLongitude) { this.farmLongitude = farmLongitude; }
    public String getLocationType() { return locationType; }
    public void setLocationType(String locationType) { this.locationType = locationType; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
