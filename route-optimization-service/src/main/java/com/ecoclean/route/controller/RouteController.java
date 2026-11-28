package com.ecoclean.route.controller;

import com.ecoclean.route.dto.RouteRequest;
import com.ecoclean.route.entity.Route;
import com.ecoclean.route.service.RouteService;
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
    public ResponseEntity<List<Route>> getAllRoutes() {
        return ResponseEntity.ok(routeService.getAllRoutes());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Route> getRouteById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(routeService.getRouteById(id));
    }

    @PostMapping("/generate")
    public ResponseEntity<Route> generateRoute(@jakarta.validation.Valid @RequestBody RouteRequest request) {
        return ResponseEntity.ok(routeService.generateRoute(request));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Route> updateStatus(@PathVariable("id") Long id,
                                             @RequestBody Map<String, String> body) {
        String status = body.get("status");
        return ResponseEntity.ok(routeService.updateRouteStatus(id, status));
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<List<Route>> getRoutesByDriver(@PathVariable("driverId") Long driverId) {
        return ResponseEntity.ok(routeService.getRoutesByDriver(driverId));
    }
}

