package com.ecoclean.route.service;

import com.ecoclean.route.client.BinServiceClient;
import com.ecoclean.route.client.BinServiceClient.BinSummary;
import com.ecoclean.route.dto.RouteRequest;
import com.ecoclean.route.dto.RouteResponse;
import com.ecoclean.route.dto.RouteResponse.Waypoint;
import com.ecoclean.route.entity.Route;
import com.ecoclean.route.exception.BadRequestException;
import com.ecoclean.route.exception.ResourceNotFoundException;
import com.ecoclean.route.repository.RouteRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RouteService {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final Set<String> VALID_STATUSES = Set.of(
            "PLANNED", "ACTIVE", "COMPLETED", "CANCELLED");

    private final RouteRepository routeRepository;
    private final BinServiceClient binServiceClient;
    private final ObjectMapper objectMapper;

    public RouteService(RouteRepository routeRepository) {
        this(routeRepository, null, new ObjectMapper());
    }

    @Autowired
    public RouteService(RouteRepository routeRepository, BinServiceClient binServiceClient, ObjectMapper objectMapper) {
        this.routeRepository = routeRepository;
        this.binServiceClient = binServiceClient;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void initSeedRoutes() {
        if (routeRepository.count() == 0) {
            routeRepository.save(Route.builder()
                    .driverId(2L) // driver1 - John EcoDriver
                    .assignedBins("2,4")
                    .routeStatus("ACTIVE")
                    .totalDistanceKm(6.4)
                    .estimatedTimeMinutes(18)
                    .waypointsJson(
                            "[{\"step\":1,\"binId\":2,\"location\":\"Downtown Metro Terminal\",\"fillLevel\":85.5},{\"step\":2,\"binId\":4,\"location\":\"Harbor Bay Promenade\",\"fillLevel\":91.0}]")
                    .build());
        }
    }

    public List<Route> getAllRoutes() {
        return routeRepository.findAll();
    }

    public Route getRouteById(Long routeId) {
        return routeRepository.findById(routeId)
                .orElseThrow(() -> new ResourceNotFoundException("Route not found: " + routeId));
    }

    @Transactional
    public Route generateRoute(RouteRequest request) {
        List<Long> rawBinIds = (request.getBinIds() != null && !request.getBinIds().isEmpty())
                ? request.getBinIds().stream().distinct().toList()
                : List.of(2L, 4L);

        List<BinSummary> bins = rawBinIds.stream()
                .map(this::resolveBinSummary)
                .collect(Collectors.toCollection(ArrayList::new));

        List<BinSummary> orderedBins = orderByNearestNeighbor(
                bins, request.getStartLatitude(), request.getStartLongitude());

        double totalDist = computeRouteDistanceKm(
                orderedBins, request.getStartLatitude(), request.getStartLongitude());
        int estTime = Math.max(5, (int) Math.round(totalDist * 3.0) + (orderedBins.size() * 4));

        String assignedBinsStr = orderedBins.stream()
                .map(b -> String.valueOf(b.getBinId()))
                .collect(Collectors.joining(","));

        Route route = Route.builder()
                .driverId(request.getDriverId() != null ? request.getDriverId() : 2L)
                .assignedBins(assignedBinsStr)
                .routeStatus("PLANNED")
                .totalDistanceKm(totalDist)
                .estimatedTimeMinutes(estTime)
                .waypointsJson(serializeWaypoints(orderedBins))
                .build();

        return routeRepository.save(route);
    }

    @Transactional
    public Route updateRouteStatus(Long routeId, String status) {
        if (status == null || status.isBlank()) {
            throw new BadRequestException("Route status is required");
        }
        String normalized = status.trim().toUpperCase();
        if (!VALID_STATUSES.contains(normalized)) {
            throw new BadRequestException("Invalid route status: " + status);
        }

        Route route = getRouteById(routeId);
        route.setRouteStatus(normalized);
        return routeRepository.save(route);
    }

    @Transactional
    public void deleteRoute(Long routeId) {
        Route route = getRouteById(routeId);
        routeRepository.delete(route);
    }

    public RouteResponse toRouteResponse(Route route) {
        List<Long> binList = (route.getAssignedBins() == null || route.getAssignedBins().isBlank())
                ? Collections.emptyList()
                : Arrays.stream(route.getAssignedBins().split(","))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .map(Long::parseLong)
                        .toList();

        List<Waypoint> waypoints = Collections.emptyList();
        if (route.getWaypointsJson() != null && !route.getWaypointsJson().isBlank()) {
            try {
                waypoints = objectMapper.readValue(
                        route.getWaypointsJson(), new TypeReference<List<Waypoint>>() {});
            } catch (JsonProcessingException ignored) {
                waypoints = Collections.emptyList();
            }
        }

        return RouteResponse.builder()
                .routeId(route.getRouteId())
                .driverId(route.getDriverId())
                .assignedBins(binList)
                .routeStatus(route.getRouteStatus())
                .totalDistanceKm(route.getTotalDistanceKm())
                .estimatedTimeMinutes(route.getEstimatedTimeMinutes())
                .waypoints(waypoints)
                .createdAt(route.getCreatedAt())
                .build();
    }

    public List<Route> getRoutesByDriver(Long driverId) {
        return routeRepository.findByDriverId(driverId);
    }

    private BinSummary resolveBinSummary(Long binId) {
        if (binServiceClient != null) {
            return binServiceClient.getBinDetails(binId);
        }
        BinSummary fallback = new BinSummary();
        fallback.setBinId(binId);
        fallback.setLocation("Municipal Bin #" + binId);
        return fallback;
    }

    private List<BinSummary> orderByNearestNeighbor(List<BinSummary> bins, Double startLat, Double startLon) {
        boolean allHaveCoords = bins.stream()
                .allMatch(b -> b.getLatitude() != null && b.getLongitude() != null);
        if (!allHaveCoords || bins.size() <= 1) {
            return bins;
        }

        List<BinSummary> remaining = new ArrayList<>(bins);
        List<BinSummary> ordered = new ArrayList<>(bins.size());
        double curLat = startLat != null ? startLat : remaining.get(0).getLatitude();
        double curLon = startLon != null ? startLon : remaining.get(0).getLongitude();

        while (!remaining.isEmpty()) {
            int bestIdx = 0;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i < remaining.size(); i++) {
                BinSummary candidate = remaining.get(i);
                double d = haversineKm(curLat, curLon, candidate.getLatitude(), candidate.getLongitude());
                if (d < bestDist) {
                    bestDist = d;
                    bestIdx = i;
                }
            }
            BinSummary next = remaining.remove(bestIdx);
            ordered.add(next);
            curLat = next.getLatitude();
            curLon = next.getLongitude();
        }
        return ordered;
    }

    private double computeRouteDistanceKm(List<BinSummary> orderedBins, Double startLat, Double startLon) {
        boolean allHaveCoords = orderedBins.stream()
                .allMatch(b -> b.getLatitude() != null && b.getLongitude() != null);
        if (!allHaveCoords) {
            return Math.round(3.2 * orderedBins.size() * 100.0) / 100.0;
        }

        double total = 0.0;
        Double prevLat = startLat;
        Double prevLon = startLon;
        for (BinSummary bin : orderedBins) {
            if (prevLat != null && prevLon != null) {
                total += haversineKm(prevLat, prevLon, bin.getLatitude(), bin.getLongitude());
            }
            prevLat = bin.getLatitude();
            prevLon = bin.getLongitude();
        }
        double rounded = Math.round(total * 100.0) / 100.0;
        return rounded > 0.0 ? rounded : Math.round(1.5 * orderedBins.size() * 100.0) / 100.0;
    }

    static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private String serializeWaypoints(List<BinSummary> orderedBins) {
        List<Map<String, Object>> waypoints = new ArrayList<>();
        for (int i = 0; i < orderedBins.size(); i++) {
            BinSummary bin = orderedBins.get(i);
            Map<String, Object> wp = new LinkedHashMap<>();
            wp.put("step", i + 1);
            wp.put("binId", bin.getBinId());
            wp.put("location", bin.getLocation() != null ? bin.getLocation() : "Municipal Bin #" + bin.getBinId());
            if (bin.getLatitude() != null) {
                wp.put("latitude", bin.getLatitude());
            }
            if (bin.getLongitude() != null) {
                wp.put("longitude", bin.getLongitude());
            }
            if (bin.getFillLevel() != null) {
                wp.put("fillLevel", bin.getFillLevel());
            }
            waypoints.add(wp);
        }
        try {
            return objectMapper.writeValueAsString(waypoints);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}
