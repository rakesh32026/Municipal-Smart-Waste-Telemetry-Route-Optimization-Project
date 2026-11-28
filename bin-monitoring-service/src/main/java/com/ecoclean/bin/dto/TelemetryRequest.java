package com.ecoclean.bin.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public class TelemetryRequest {

    @NotNull(message = "Fill level is required")
    @DecimalMin(value = "0.0", message = "Fill level cannot be less than 0.0%")
    @DecimalMax(value = "100.0", message = "Fill level cannot exceed 100.0%")
    private Double fillLevel;

    @DecimalMin(value = "0.0", message = "Battery percentage cannot be less than 0.0%")
    @DecimalMax(value = "100.0", message = "Battery percentage cannot exceed 100.0%")
    private Double batteryPercentage;

    private String sensorNotes;

    public TelemetryRequest() {
    }

    public TelemetryRequest(Double fillLevel, Double batteryPercentage, String sensorNotes) {
        this.fillLevel = fillLevel;
        this.batteryPercentage = batteryPercentage;
        this.sensorNotes = sensorNotes;
    }

    public Double getFillLevel() {
        return fillLevel;
    }

    public void setFillLevel(Double fillLevel) {
        this.fillLevel = fillLevel;
    }

    public Double getBatteryPercentage() {
        return batteryPercentage;
    }

    public void setBatteryPercentage(Double batteryPercentage) {
        this.batteryPercentage = batteryPercentage;
    }

    public String getSensorNotes() {
        return sensorNotes;
    }

    public void setSensorNotes(String sensorNotes) {
        this.sensorNotes = sensorNotes;
    }

    public static TelemetryRequestBuilder builder() {
        return new TelemetryRequestBuilder();
    }

    public static class TelemetryRequestBuilder {
        private Double fillLevel;
        private Double batteryPercentage;
        private String sensorNotes;

        public TelemetryRequestBuilder fillLevel(Double fillLevel) {
            this.fillLevel = fillLevel;
            return this;
        }

        public TelemetryRequestBuilder batteryPercentage(Double batteryPercentage) {
            this.batteryPercentage = batteryPercentage;
            return this;
        }

        public TelemetryRequestBuilder sensorNotes(String sensorNotes) {
            this.sensorNotes = sensorNotes;
            return this;
        }

        public TelemetryRequest build() {
            return new TelemetryRequest(fillLevel, batteryPercentage, sensorNotes);
        }
    }
}
