package com.ecoclean.collection.dto;

import jakarta.validation.constraints.NotNull;

public class PickupRequest {

    @NotNull(message = "Bin ID is required")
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

    public static PickupRequestBuilder builder() {
        return new PickupRequestBuilder();
    }

    public static class PickupRequestBuilder {
        private Long binId;
        private Long driverId;
        private String notes;

        public PickupRequestBuilder binId(Long binId) {
            this.binId = binId;
            return this;
        }

        public PickupRequestBuilder driverId(Long driverId) {
            this.driverId = driverId;
            return this;
        }

        public PickupRequestBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public PickupRequest build() {
            return new PickupRequest(binId, driverId, notes);
        }
    }
}
