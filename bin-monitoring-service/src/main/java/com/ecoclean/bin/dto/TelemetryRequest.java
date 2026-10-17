package com.ecoclean.bin.dto;

public class TelemetryRequest {
    private Double fillLevel;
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
}
