package com.ecoclean.route.dto;

import java.util.List;

public class RouteRequest {
    private Long driverId;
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
}
