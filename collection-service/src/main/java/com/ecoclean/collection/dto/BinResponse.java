package com.ecoclean.collection.dto;

import java.time.LocalDateTime;

public class BinResponse {
    private Long binId;
    private String location;
    private Double fillLevel;
    private LocalDateTime lastUpdated;
    private Integer capacityLiters;
    private String status;
    private Double latitude;
    private Double longitude;

    public BinResponse() {
    }

    public BinResponse(Long binId, String location, Double fillLevel, LocalDateTime lastUpdated, Integer capacityLiters, String status, Double latitude, Double longitude) {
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

    public static BinResponseBuilder builder() {
        return new BinResponseBuilder();
    }

    public static class BinResponseBuilder {
        private Long binId;
        private String location;
        private Double fillLevel;
        private LocalDateTime lastUpdated;
        private Integer capacityLiters;
        private String status;
        private Double latitude;
        private Double longitude;

        public BinResponseBuilder binId(Long binId) {
            this.binId = binId;
            return this;
        }
        public BinResponseBuilder location(String location) {
            this.location = location;
            return this;
        }
        public BinResponseBuilder fillLevel(Double fillLevel) {
            this.fillLevel = fillLevel;
            return this;
        }
        public BinResponseBuilder lastUpdated(LocalDateTime lastUpdated) {
            this.lastUpdated = lastUpdated;
            return this;
        }
        public BinResponseBuilder capacityLiters(Integer capacityLiters) {
            this.capacityLiters = capacityLiters;
            return this;
        }
        public BinResponseBuilder status(String status) {
            this.status = status;
            return this;
        }
        public BinResponseBuilder latitude(Double latitude) {
            this.latitude = latitude;
            return this;
        }
        public BinResponseBuilder longitude(Double longitude) {
            this.longitude = longitude;
            return this;
        }
        public BinResponse build() {
            return new BinResponse(binId, location, fillLevel, lastUpdated, capacityLiters, status, latitude, longitude);
        }
    }
}
