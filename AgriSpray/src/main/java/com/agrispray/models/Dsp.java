package com.agrispray.models;

import jakarta.persistence.*;

@Entity
@Table(name = "dsps")
public class Dsp {
    @Id
    private String id;

    @Column(name = "dsp_name")
    private String dspName;

    @Column(name = "owner_name")
    private String ownerName;

    private String phone;

    @Column(name = "drone_model")
    private String droneModel;

    @Column(name = "rate_per_acre")
    private Double ratePerAcre;

    private Float rating;

    @Column(name = "jobs_completed")
    private Integer jobsCompleted = 0;

    @Column(name = "rating_count")
    private Integer ratingCount = 0;

    @Column(name = "is_available", nullable = false, columnDefinition = "boolean default true")
    private boolean isAvailable = true;

    private Double latitude;
    private Double longitude;

    @Column(name = "fcm_token")
    private String fcmToken;

    @Column(name = "photo_url")
    private String photoUrl;

    // Percentage of each order's amount that belongs to the company. Null
    // means "use the platform default" (see company.default-commission-percent).
    @Column(name = "commission_percent")
    private Double commissionPercent;

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getDspName() { return dspName; }
    public void setDspName(String dspName) { this.dspName = dspName; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDroneModel() { return droneModel; }
    public void setDroneModel(String droneModel) { this.droneModel = droneModel; }
    public Double getRatePerAcre() { return ratePerAcre; }
    public void setRatePerAcre(Double ratePerAcre) { this.ratePerAcre = ratePerAcre; }
    public Float getRating() { return rating; }
    public void setRating(Float rating) { this.rating = rating; }
    public Integer getJobsCompleted() { return jobsCompleted; }
    public void setJobsCompleted(Integer jobsCompleted) { this.jobsCompleted = jobsCompleted; }
    public Integer getRatingCount() { return ratingCount; }
    public void setRatingCount(Integer ratingCount) { this.ratingCount = ratingCount; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
    public boolean getIsAvailable() { return isAvailable; }
    public void setIsAvailable(boolean isAvailable) { this.isAvailable = isAvailable; }
    public Double getCommissionPercent() { return commissionPercent; }
    public void setCommissionPercent(Double commissionPercent) { this.commissionPercent = commissionPercent; }
}
