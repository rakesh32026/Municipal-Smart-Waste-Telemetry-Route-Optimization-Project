package com.ecoclean.route.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class RouteRequest {

    private Long driverId;

    @NotEmpty(message = "Bin IDs list cannot be empty")
    private List<Long> binIds;

    private Double startLatitude;
    private Double startLongitude;

    public RouteRequest() {
    }

    public RouteRequest(Long driverId, List<Long> binIds, Double startLatitude, Double startLongitude) {
        this.driverId = driverId;
        this.binIds = binIds;
        this.startLatitude = startLatitude;
        this.startLongitude = startLongitude;
    }

    public Long getDriverId() {
        return driverId;
    }

    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }

    public List<Long> getBinIds() {
        return binIds;
    }

    public void setBinIds(List<Long> binIds) {
        this.binIds = binIds;
    }

    public Double getStartLatitude() {
        return startLatitude;
    }

    public void setStartLatitude(Double startLatitude) {
        this.startLatitude = startLatitude;
    }

    public Double getStartLongitude() {
        return startLongitude;
    }

    public void setStartLongitude(Double startLongitude) {
        this.startLongitude = startLongitude;
    }

    public static RouteRequestBuilder builder() {
        return new RouteRequestBuilder();
    }

    public static class RouteRequestBuilder {
        private Long driverId;
        private List<Long> binIds;
        private Double startLatitude;
        private Double startLongitude;

        public RouteRequestBuilder driverId(Long driverId) {
            this.driverId = driverId;
            return this;
        }

        public RouteRequestBuilder binIds(List<Long> binIds) {
            this.binIds = binIds;
            return this;
        }

        public RouteRequestBuilder startLatitude(Double startLatitude) {
            this.startLatitude = startLatitude;
            return this;
        }

        public RouteRequestBuilder startLongitude(Double startLongitude) {
            this.startLongitude = startLongitude;
            return this;
        }

        public RouteRequest build() {
            return new RouteRequest(driverId, binIds, startLatitude, startLongitude);
        }
    }
}
