package com.ecoclean.route.service;

import com.ecoclean.route.dto.RouteRequest;
import com.ecoclean.route.dto.RouteResponse;
import com.ecoclean.route.entity.Route;
import com.ecoclean.route.repository.RouteRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RouteService {

    private final RouteRepository routeRepository;

    public RouteService(RouteRepository routeRepository) {
        this.routeRepository = routeRepository;
    }

    @PostConstruct
    public void initSeedRoutes() {
        if (routeRepository.count() == 0) {
            routeRepository.save(Route.builder()
                    .driverId(1L)
                    .assignedBins("2,4")
                    .routeStatus("ACTIVE")
                    .totalDistanceKm(6.4)
                    .estimatedTimeMinutes(18)
                    .waypointsJson("[{\"step\":1,\"binId\":2,\"location\":\"Downtown Metro Terminal\",\"fillLevel\":85.5},{\"step\":2,\"binId\":4,\"location\":\"Harbor Bay Promenade\",\"fillLevel\":91.0}]")
                    .build());
        }
    }

    public List<Route> getAllRoutes() {
        return routeRepository.findAll();
    }

    public Route getRouteById(Long routeId) {
        return routeRepository.findById(routeId)
                .orElseThrow(() -> new RuntimeException("Route not found: " + routeId));
    }

    public Route generateRoute(RouteRequest request) {
        List<Long> binIds = request.getBinIds() != null ? request.getBinIds() : List.of(2L, 4L);
        String assignedBinsStr = binIds.stream().map(String::valueOf).collect(Collectors.joining(","));

        // Calculate distance and waypoints optimization
        double totalDist = 3.2 * binIds.size(); // Heuristic estimation
        int estTime = (int) (totalDist * 3) + 5; // 3 min per km + 5 min pickup buffer

        StringBuilder waypointsBuilder = new StringBuilder("[");
        for (int i = 0; i < binIds.size(); i++) {
            Long bId = binIds.get(i);
            waypointsBuilder.append("{\"step\":").append(i + 1)
                    .append(",\"binId\":").append(bId)
                    .append(",\"location\":\"Municipal Bin #").append(bId).append("\"}");
            if (i < binIds.size() - 1) {
                waypointsBuilder.append(",");
            }
        }
        waypointsBuilder.append("]");

        Route route = Route.builder()
                .driverId(request.getDriverId() != null ? request.getDriverId() : 1L)
                .assignedBins(assignedBinsStr)
                .routeStatus("PLANNED")
                .totalDistanceKm(totalDist)
                .estimatedTimeMinutes(estTime)
                .waypointsJson(waypointsBuilder.toString())
                .build();

        return routeRepository.save(route);
    }

    public Route updateRouteStatus(Long routeId, String status) {
        Route route = getRouteById(routeId);
        route.setRouteStatus(status.toUpperCase());
        return routeRepository.save(route);
    }

    public List<Route> getRoutesByDriver(Long driverId) {
        return routeRepository.findByDriverId(driverId);
    }
}

