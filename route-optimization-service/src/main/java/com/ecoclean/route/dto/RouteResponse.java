package com.ecoclean.route.dto;

import java.time.LocalDateTime;
import java.util.List;

public class RouteResponse {
    private Long routeId;
    private Long driverId;
    private List<Long> assignedBins;
    private String routeStatus;
    private Double totalDistanceKm;
    private Integer estimatedTimeMinutes;
    private List<Waypoint> waypoints;
    private LocalDateTime createdAt;

    public RouteResponse() {
    }

    public RouteResponse(Long routeId, Long driverId, List<Long> assignedBins, String routeStatus, Double totalDistanceKm, Integer estimatedTimeMinutes, List<Waypoint> waypoints, LocalDateTime createdAt) {
        this.routeId = routeId;
        this.driverId = driverId;
        this.assignedBins = assignedBins;
        this.routeStatus = routeStatus;
        this.totalDistanceKm = totalDistanceKm;
        this.estimatedTimeMinutes = estimatedTimeMinutes;
        this.waypoints = waypoints;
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
    public List<Long> getAssignedBins() {
        return assignedBins;
    }
    public void setAssignedBins(List<Long> assignedBins) {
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
    public List<Waypoint> getWaypoints() {
        return waypoints;
    }
    public void setWaypoints(List<Waypoint> waypoints) {
        this.waypoints = waypoints;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public static RouteResponseBuilder builder() {
        return new RouteResponseBuilder();
    }

    public static class RouteResponseBuilder {
        private Long routeId;
        private Long driverId;
        private List<Long> assignedBins;
        private String routeStatus;
        private Double totalDistanceKm;
        private Integer estimatedTimeMinutes;
        private List<Waypoint> waypoints;
        private LocalDateTime createdAt;

        public RouteResponseBuilder routeId(Long routeId) {
            this.routeId = routeId;
            return this;
        }
        public RouteResponseBuilder driverId(Long driverId) {
            this.driverId = driverId;
            return this;
        }
        public RouteResponseBuilder assignedBins(List<Long> assignedBins) {
            this.assignedBins = assignedBins;
            return this;
        }
        public RouteResponseBuilder routeStatus(String routeStatus) {
            this.routeStatus = routeStatus;
            return this;
        }
        public RouteResponseBuilder totalDistanceKm(Double totalDistanceKm) {
            this.totalDistanceKm = totalDistanceKm;
            return this;
        }
        public RouteResponseBuilder estimatedTimeMinutes(Integer estimatedTimeMinutes) {
            this.estimatedTimeMinutes = estimatedTimeMinutes;
            return this;
        }
        public RouteResponseBuilder waypoints(List<Waypoint> waypoints) {
            this.waypoints = waypoints;
            return this;
        }
        public RouteResponseBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }
        public RouteResponse build() {
            return new RouteResponse(routeId, driverId, assignedBins, routeStatus, totalDistanceKm, estimatedTimeMinutes, waypoints, createdAt);
        }
    }

    public static class Waypoint {
        private Integer step;
        private Long binId;
        private String location;
        private Double latitude;
        private Double longitude;
        private Double fillLevel;

        public Waypoint() {
        }

        public Waypoint(Integer step, Long binId, String location, Double latitude, Double longitude, Double fillLevel) {
            this.step = step;
            this.binId = binId;
            this.location = location;
            this.latitude = latitude;
            this.longitude = longitude;
            this.fillLevel = fillLevel;
        }

        public Integer getStep() {
            return step;
        }
        public void setStep(Integer step) {
            this.step = step;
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
        public Double getFillLevel() {
            return fillLevel;
        }
        public void setFillLevel(Double fillLevel) {
            this.fillLevel = fillLevel;
        }

        public static WaypointBuilder builder() {
            return new WaypointBuilder();
        }

        public static class WaypointBuilder {
            private Integer step;
            private Long binId;
            private String location;
            private Double latitude;
            private Double longitude;
            private Double fillLevel;

            public WaypointBuilder step(Integer step) {
                this.step = step;
                return this;
            }
            public WaypointBuilder binId(Long binId) {
                this.binId = binId;
                return this;
            }
            public WaypointBuilder location(String location) {
                this.location = location;
                return this;
            }
            public WaypointBuilder latitude(Double latitude) {
                this.latitude = latitude;
                return this;
            }
            public WaypointBuilder longitude(Double longitude) {
                this.longitude = longitude;
                return this;
            }
            public WaypointBuilder fillLevel(Double fillLevel) {
                this.fillLevel = fillLevel;
                return this;
            }
            public Waypoint build() {
                return new Waypoint(step, binId, location, latitude, longitude, fillLevel);
            }
        }
    }
}
