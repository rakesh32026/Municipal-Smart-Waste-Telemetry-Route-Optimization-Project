package com.ecoclean.route;

import com.ecoclean.route.client.BinServiceClient;
import com.ecoclean.route.client.BinServiceClient.BinSummary;
import com.ecoclean.route.dto.RouteRequest;
import com.ecoclean.route.entity.Route;
import com.ecoclean.route.exception.ResourceNotFoundException;
import com.ecoclean.route.repository.RouteRepository;
import com.ecoclean.route.service.RouteService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

@SpringBootTest
@ActiveProfiles("test")
class RouteOptimizationServiceApplicationTests {

    @Autowired
    private RouteService routeService;

    @Autowired
    private RouteRepository routeRepository;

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
        Assertions.assertTrue(route.getEstimatedTimeMinutes() > 0);
        Assertions.assertNotNull(route.getWaypointsJson());
    }

    @Test
    void testUpdateRouteStatus() {
        RouteRequest req = new RouteRequest(2L, List.of(1L, 3L), 40.7850, -73.9682);
        Route route = routeService.generateRoute(req);

        Route updated = routeService.updateRouteStatus(route.getRouteId(), "ACTIVE");
        Assertions.assertEquals("ACTIVE", updated.getRouteStatus());
    }

    @Test
    void testGetRouteById_NotFound_ThrowsResourceNotFoundException() {
        Assertions.assertThrows(ResourceNotFoundException.class, () -> routeService.getRouteById(9999L));
    }

    @Test
    void testGetRoutesByDriver() {
        List<Route> routes = routeService.getRoutesByDriver(1L);
        Assertions.assertNotNull(routes);
        Assertions.assertTrue(routes.stream().allMatch(r -> Long.valueOf(1L).equals(r.getDriverId())));
    }

    @Test
    void testGetAllRoutes() {
        List<Route> routes = routeService.getAllRoutes();
        Assertions.assertFalse(routes.isEmpty());
    }

    @Test
    void testHaversineNearestNeighborOrdering() {
        BinServiceClient mockClient = Mockito.mock(BinServiceClient.class);

        BinSummary farBin = new BinSummary();
        farBin.setBinId(4L);
        farBin.setLocation("Harbor Bay Promenade");
        farBin.setLatitude(40.706086);
        farBin.setLongitude(-74.008851);
        farBin.setFillLevel(91.0);

        BinSummary nearBin = new BinSummary();
        nearBin.setBinId(2L);
        nearBin.setLocation("Downtown Metro Terminal");
        nearBin.setLatitude(40.758896);
        nearBin.setLongitude(-73.985130);
        nearBin.setFillLevel(85.5);

        Mockito.when(mockClient.getBinDetails(4L)).thenReturn(farBin);
        Mockito.when(mockClient.getBinDetails(2L)).thenReturn(nearBin);

        RouteService spatialService = new RouteService(routeRepository, mockClient, new ObjectMapper());
        // Pass far bin first; starting near Midtown (40.7588, -73.9851) should reorder
        // nearBin (2) before farBin (4)
        Route route = spatialService.generateRoute(new RouteRequest(2L, List.of(4L, 2L), 40.7588, -73.9851));

        Assertions.assertEquals("2,4", route.getAssignedBins());
        Assertions.assertTrue(route.getTotalDistanceKm() > 5.0 && route.getTotalDistanceKm() < 8.0);
        Assertions.assertTrue(route.getWaypointsJson().contains("Downtown Metro Terminal"));
        assertThat(route.getTotalDistanceKm()).isBetween(5.0, 8.0);
        assertThat(route.getWaypointsJson()).contains("Downtown Metro Terminal", "Harbor Bay Promenade");
    }
}
