package com.agrispray.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "farms")
public class Farm {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "farm_id", unique = true)
    private String farmId;

    @Column(name = "user_id")
    private String userId; // Links to User.uid

    @Column(name = "farm_name")
    private String farmName;

    private String acres;

    @Column(name = "crop_type")
    private String cropType;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public Farm() {
        this.createdAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public String getFarmId() { return farmId; }
    public void setFarmId(String farmId) { this.farmId = farmId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getFarmName() { return farmName; }
    public void setFarmName(String farmName) { this.farmName = farmName; }
    public String getAcres() { return acres; }
    public void setAcres(String acres) { this.acres = acres; }
    public String getCropType() { return cropType; }
    public void setCropType(String cropType) { this.cropType = cropType; }
}