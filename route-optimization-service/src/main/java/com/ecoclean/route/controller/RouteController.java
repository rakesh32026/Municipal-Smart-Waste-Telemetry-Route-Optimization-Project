package com.ecoclean.route.controller;

import com.ecoclean.route.dto.RouteRequest;
import com.ecoclean.route.dto.RouteResponse;
import com.ecoclean.route.service.RouteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/routes")
@CrossOrigin(origins = "*")
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @GetMapping
    public ResponseEntity<List<RouteResponse>> getAllRoutes() {
        return ResponseEntity.ok(routeService.getAllRoutes().stream()
                .map(routeService::toRouteResponse)
                .toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RouteResponse> getRouteById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(routeService.toRouteResponse(routeService.getRouteById(id)));
    }

    @PostMapping("/generate")
    public ResponseEntity<RouteResponse> generateRoute(@jakarta.validation.Valid @RequestBody RouteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(routeService.toRouteResponse(routeService.generateRoute(request)));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<RouteResponse> updateStatus(@PathVariable("id") Long id,
            @RequestBody Map<String, String> body) {
        String status = body.get("status");
        return ResponseEntity.ok(routeService.toRouteResponse(routeService.updateRouteStatus(id, status)));
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<List<RouteResponse>> getRoutesByDriver(@PathVariable("driverId") Long driverId) {
        return ResponseEntity.ok(routeService.getRoutesByDriver(driverId).stream()
                .map(routeService::toRouteResponse)
                .toList());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoute(@PathVariable("id") Long id) {
        routeService.deleteRoute(id);
        return ResponseEntity.noContent().build();
    }
}
