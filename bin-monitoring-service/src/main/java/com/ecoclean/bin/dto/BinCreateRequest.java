package com.ecoclean.bin.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Validated request payload for creating a new smart waste bin.
 */
public class BinCreateRequest {

    @NotBlank(message = "Location is required")
    private String location;

    @DecimalMin(value = "0.0", message = "Fill level cannot be less than 0.0%")
    @DecimalMax(value = "100.0", message = "Fill level cannot exceed 100.0%")
    private Double fillLevel;

    @Min(value = 1, message = "Capacity must be at least 1 liter")
    private Integer capacityLiters;

    private Double latitude;
    private Double longitude;

    public BinCreateRequest() {
    }

    public BinCreateRequest(String location, Double fillLevel, Integer capacityLiters, Double latitude, Double longitude) {
        this.location = location;
        this.fillLevel = fillLevel;
        this.capacityLiters = capacityLiters;
        this.latitude = latitude;
        this.longitude = longitude;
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
    public Integer getCapacityLiters() {
        return capacityLiters;
    }
    public void setCapacityLiters(Integer capacityLiters) {
        this.capacityLiters = capacityLiters;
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
}

