package com.ecoclean.route;

import com.ecoclean.route.dto.RouteRequest;
import com.ecoclean.route.entity.Route;
import com.ecoclean.route.service.RouteService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class RouteOptimizationServiceApplicationTests {

    @Autowired
    private RouteService routeService;

    @Test
    void contextLoads() {
        Assertions.assertNotNull(routeService);
    }

    @Test
    void testRouteGeneration() {
        RouteRequest req = new RouteRequest(1L, List.of(2L, 4L), 40.7588, -73.9851);
        Route route = routeService.generateRoute(req);

        Assertions.assertNotNull(route);
        Assertions.assertEquals(1L, route.getDriverId());
        Assertions.assertEquals("2,4", route.getAssignedBins());
        Assertions.assertEquals("PLANNED", route.getRouteStatus());
        Assertions.assertTrue(route.getTotalDistanceKm() > 0);
    }
}

