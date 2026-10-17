package com.ecoclean.collection.dto;

public class PickupRequest {
    private Long binId;
    private Long driverId;
    private String notes;

    public PickupRequest() {
    }

    public PickupRequest(Long binId, Long driverId, String notes) {
        this.binId = binId;
        this.driverId = driverId;
        this.notes = notes;
    }

    public Long getBinId() {
        return binId;
    }
    public void setBinId(Long binId) {
        this.binId = binId;
    }
    public Long getDriverId() {
        return driverId;
    }
    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }
    public String getNotes() {
        return notes;
    }
    public void setNotes(String notes) {
        this.notes = notes;
    }
}
