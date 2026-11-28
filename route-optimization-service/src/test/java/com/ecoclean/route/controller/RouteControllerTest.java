package com.ecoclean.route.controller;

import com.ecoclean.route.dto.RouteRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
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

        @Value("${jwt.secret:EcoCleanSecretKeyForJWTAuthentication2026VerySecureWithMinimum256BitsLengthForHMACSHA256}")
        private String jwtSecret;

        private String tokenFor(String username, String role) {
                SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
                return "Bearer " + Jwts.builder()
                                .subject(username)
                                .claim("role", role)
                                .issuedAt(new Date())
                                .expiration(new Date(System.currentTimeMillis() + 600_000))
                                .signWith(key)
                                .compact();
        }

        @Test
        void testGetAllRoutes_Unauthenticated_Returns401() throws Exception {
                mockMvc.perform(get("/routes"))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.error").value("Unauthorized"));
        }

        @Test
        void testGetAllRoutes_Returns200() throws Exception {
                MvcResult result = mockMvc.perform(get("/routes")
                                .header("Authorization", tokenFor("driver1", "DRIVER")))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$").isArray())
                                .andReturn();

                assertThat(result.getResponse().getContentAsString()).contains("assignedBins");
        }

        @Test
        void testGetRouteById_Success_Returns200() throws Exception {
                mockMvc.perform(get("/routes/1")
                                .header("Authorization", tokenFor("driver1", "DRIVER")))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.routeId").value(1));
        }

        @Test
        void testGetRouteById_NotFound_Returns404() throws Exception {
                mockMvc.perform(get("/routes/9999")
                                .header("Authorization", tokenFor("admin", "ADMIN")))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.error").value("Resource Not Found"));
        }

        @Test
        void testGenerateRoute_Success_Returns201WithRouteResponse() throws Exception {
                RouteRequest req = new RouteRequest(2L, List.of(2L, 4L), 40.7588, -73.9851);

                MvcResult result = mockMvc.perform(post("/routes/generate")
                                .header("Authorization", tokenFor("admin", "ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.driverId").value(2))
                                .andExpect(jsonPath("$.routeStatus").value("PLANNED"))
                                .andExpect(jsonPath("$.totalDistanceKm").isNumber())
                                .andExpect(jsonPath("$.assignedBins").isArray())
                                .andExpect(jsonPath("$.waypoints").isArray())
                                .andReturn();

                Long createdId = objectMapper.readTree(result.getResponse().getContentAsString()).get("routeId")
                                .asLong();
                assertThat(createdId).isPositive();

                mockMvc.perform(delete("/routes/" + createdId)
                                .header("Authorization", tokenFor("driver1", "DRIVER")))
                                .andExpect(status().isForbidden());

                mockMvc.perform(delete("/routes/" + createdId)
                                .header("Authorization", tokenFor("admin", "ADMIN")))
                                .andExpect(status().isNoContent());
        }

        @Test
        void testGenerateRoute_DriverRole_Returns403() throws Exception {
                RouteRequest req = new RouteRequest(2L, List.of(2L, 4L), 40.7588, -73.9851);

                mockMvc.perform(post("/routes/generate")
                                .header("Authorization", tokenFor("driver1", "DRIVER"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.error").value("Forbidden"));
        }

        @Test
        void testGenerateRoute_ValidationFailure_EmptyBinIds_Returns400() throws Exception {
                RouteRequest req = new RouteRequest(2L, Collections.emptyList(), 40.7588, -73.9851);

                mockMvc.perform(post("/routes/generate")
                                .header("Authorization", tokenFor("admin", "ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").value("Validation Error"));
        }

        @Test
        void testUpdateStatus_Returns200() throws Exception {
                mockMvc.perform(put("/routes/1/status")
                                .header("Authorization", tokenFor("driver1", "DRIVER"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("status", "COMPLETED"))))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.routeStatus").value("COMPLETED"));
        }

        @Test
        void testGetRoutesByDriver_Returns200() throws Exception {
                mockMvc.perform(get("/routes/driver/2")
                                .header("Authorization", tokenFor("driver1", "DRIVER")))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$").isArray());
        }

        @Test
        void testUpdateStatus_MissingStatus_Returns400() throws Exception {
                mockMvc.perform(put("/routes/1/status")
                                .header("Authorization", tokenFor("driver1", "DRIVER"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").value("Bad Request"));
        }

        @Test
        void testUpdateStatus_InvalidStatus_Returns400() throws Exception {
                mockMvc.perform(put("/routes/1/status")
                                .header("Authorization", tokenFor("driver1", "DRIVER"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of("status", "INVALID"))))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").value("Bad Request"));
        }
}