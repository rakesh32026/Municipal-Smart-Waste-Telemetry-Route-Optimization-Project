package com.ecoclean.route.controller;

import com.ecoclean.route.dto.RouteRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RouteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testGetAllRoutes_Returns200() throws Exception {
        mockMvc.perform(get("/routes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void testGetRouteById_Success_Returns200() throws Exception {
        mockMvc.perform(get("/routes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routeId").value(1));
    }

    @Test
    void testGetRouteById_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/routes/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Resource Not Found"));
    }

    @Test
    void testGenerateRoute_Success_Returns200() throws Exception {
        RouteRequest req = new RouteRequest(1L, List.of(2L, 4L), 40.7588, -73.9851);

        mockMvc.perform(post("/routes/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driverId").value(1))
                .andExpect(jsonPath("$.routeStatus").value("PLANNED"))
                .andExpect(jsonPath("$.totalDistanceKm").isNumber());
    }

    @Test
    void testGenerateRoute_ValidationFailure_EmptyBinIds_Returns400() throws Exception {
        RouteRequest req = new RouteRequest(1L, Collections.emptyList(), 40.7588, -73.9851);

        mockMvc.perform(post("/routes/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }

    @Test
    void testUpdateStatus_Returns200() throws Exception {
        mockMvc.perform(put("/routes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.routeStatus").value("COMPLETED"));
    }

    @Test
    void testGetRoutesByDriver_Returns200() throws Exception {
        mockMvc.perform(get("/routes/driver/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void testUpdateStatus_MissingStatus_Returns400() throws Exception {
        mockMvc.perform(put("/routes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void testUpdateStatus_InvalidStatus_Returns400() throws Exception {
        mockMvc.perform(put("/routes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "INVALID"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }
}
