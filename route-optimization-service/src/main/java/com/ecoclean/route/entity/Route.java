package com.ecoclean.route.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "routes")
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "route_id")
    private Long routeId;

    @Column(name = "driver_id", nullable = false)
    private Long driverId;

    @Column(name = "assigned_bins", nullable = false, length = 1000)
    private String assignedBins; // Comma separated bin IDs or JSON list e.g. "2,4"

    @Column(name = "route_status", nullable = false)
    private String routeStatus; // PLANNED, ACTIVE, COMPLETED

    private Double totalDistanceKm;

    private Integer estimatedTimeMinutes;

    @Column(length = 2000)
    private String waypointsJson;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.routeStatus == null) {
            this.routeStatus = "PLANNED";
        }
    }

    public Route() {
    }

    public Route(Long routeId, Long driverId, String assignedBins, String routeStatus, Double totalDistanceKm, Integer estimatedTimeMinutes, String waypointsJson, LocalDateTime createdAt) {
        this.routeId = routeId;
        this.driverId = driverId;
        this.assignedBins = assignedBins;
        this.routeStatus = routeStatus;
        this.totalDistanceKm = totalDistanceKm;
        this.estimatedTimeMinutes = estimatedTimeMinutes;
        this.waypointsJson = waypointsJson;
        this.createdAt = createdAt;
    }

    public Long getRouteId() {
        return routeId;
    }
    public void setRouteId(Long routeId) {
        this.routeId = routeId;
    }
    public Long getDriverId() {
        return driverId;
    }
    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }
    public String getAssignedBins() {
        return assignedBins;
    }
    public void setAssignedBins(String assignedBins) {
        this.assignedBins = assignedBins;
    }
    public String getRouteStatus() {
        return routeStatus;
    }
    public void setRouteStatus(String routeStatus) {
        this.routeStatus = routeStatus;
    }
    public Double getTotalDistanceKm() {
        return totalDistanceKm;
    }
    public void setTotalDistanceKm(Double totalDistanceKm) {
        this.totalDistanceKm = totalDistanceKm;
    }
    public Integer getEstimatedTimeMinutes() {
        return estimatedTimeMinutes;
    }
    public void setEstimatedTimeMinutes(Integer estimatedTimeMinutes) {
        this.estimatedTimeMinutes = estimatedTimeMinutes;
    }
    public String getWaypointsJson() {
        return waypointsJson;
    }
    public void setWaypointsJson(String waypointsJson) {
        this.waypointsJson = waypointsJson;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public static RouteBuilder builder() {
        return new RouteBuilder();
    }

    public static class RouteBuilder {
        private Long routeId;
        private Long driverId;
        private String assignedBins;
        private String routeStatus;
        private Double totalDistanceKm;
        private Integer estimatedTimeMinutes;
        private String waypointsJson;
        private LocalDateTime createdAt;

        public RouteBuilder routeId(Long routeId) {
            this.routeId = routeId;
            return this;
        }
        public RouteBuilder driverId(Long driverId) {
            this.driverId = driverId;
            return this;
        }
        public RouteBuilder assignedBins(String assignedBins) {
            this.assignedBins = assignedBins;
            return this;
        }
        public RouteBuilder routeStatus(String routeStatus) {
            this.routeStatus = routeStatus;
            return this;
        }
        public RouteBuilder totalDistanceKm(Double totalDistanceKm) {
            this.totalDistanceKm = totalDistanceKm;
            return this;
        }
        public RouteBuilder estimatedTimeMinutes(Integer estimatedTimeMinutes) {
            this.estimatedTimeMinutes = estimatedTimeMinutes;
            return this;
        }
        public RouteBuilder waypointsJson(String waypointsJson) {
            this.waypointsJson = waypointsJson;
            return this;
        }
        public RouteBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }
        public Route build() {
            return new Route(routeId, driverId, assignedBins, routeStatus, totalDistanceKm, estimatedTimeMinutes, waypointsJson, createdAt);
        }
    }
}
