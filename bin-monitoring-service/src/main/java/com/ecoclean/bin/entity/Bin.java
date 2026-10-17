package com.ecoclean.bin.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bins")
public class Bin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bin_id")
    private Long binId;

    @Column(nullable = false)
    private String location;

    @Column(name = "fill_level", nullable = false)
    private Double fillLevel; // Percentage 0.0 to 100.0

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    private Integer capacityLiters;

    private String status; // NORMAL, ALERT, FULL

    private Double latitude;

    private Double longitude;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.lastUpdated = LocalDateTime.now();
        if (this.fillLevel != null) {
            if (this.fillLevel >= 80.0) {
                this.status = "FULL";
            } else if (this.fillLevel >= 60.0) {
                this.status = "ALERT";
            } else {
                this.status = "NORMAL";
            }
        }
    }

    public Bin() {
    }

    public Bin(Long binId, String location, Double fillLevel, LocalDateTime lastUpdated, Integer capacityLiters, String status, Double latitude, Double longitude) {
        this.binId = binId;
        this.location = location;
        this.fillLevel = fillLevel;
        this.lastUpdated = lastUpdated;
        this.capacityLiters = capacityLiters;
        this.status = status;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public Long getBinId() {
        return binId;
    }
    public void setBinId(Long binId) {
        this.binId = binId;
    }
    public String getLocation() {
        return location;
    }
    public void setLocation(String location) {
        this.location = location;
    }
    public Double getFillLevel() {
        return fillLevel;
    }
    public void setFillLevel(Double fillLevel) {
        this.fillLevel = fillLevel;
    }
    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }
    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
    public Integer getCapacityLiters() {
        return capacityLiters;
    }
    public void setCapacityLiters(Integer capacityLiters) {
        this.capacityLiters = capacityLiters;
    }
    public String getStatus() {
        return status;
    }
    public void setStatus(String status) {
        this.status = status;
    }
    public Double getLatitude() {
        return latitude;
    }
    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }
    public Double getLongitude() {
        return longitude;
    }
    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public static BinBuilder builder() {
        return new BinBuilder();
    }

    public static class BinBuilder {
        private Long binId;
        private String location;
        private Double fillLevel;
        private LocalDateTime lastUpdated;
        private Integer capacityLiters;
        private String status;
        private Double latitude;
        private Double longitude;

        public BinBuilder binId(Long binId) {
            this.binId = binId;
            return this;
        }
        public BinBuilder location(String location) {
            this.location = location;
            return this;
        }
        public BinBuilder fillLevel(Double fillLevel) {
            this.fillLevel = fillLevel;
            return this;
        }
        public BinBuilder lastUpdated(LocalDateTime lastUpdated) {
            this.lastUpdated = lastUpdated;
            return this;
        }
        public BinBuilder capacityLiters(Integer capacityLiters) {
            this.capacityLiters = capacityLiters;
            return this;
        }
        public BinBuilder status(String status) {
            this.status = status;
            return this;
        }
        public BinBuilder latitude(Double latitude) {
            this.latitude = latitude;
            return this;
        }
        public BinBuilder longitude(Double longitude) {
            this.longitude = longitude;
            return this;
        }
        public Bin build() {
            return new Bin(binId, location, fillLevel, lastUpdated, capacityLiters, status, latitude, longitude);
        }
    }
}
