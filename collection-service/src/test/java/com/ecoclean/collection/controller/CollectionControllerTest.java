package com.ecoclean.collection.controller;

import com.ecoclean.collection.dto.PickupRequest;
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
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CollectionControllerTest {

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
    void testGetAllCollections_Unauthenticated_Returns401() throws Exception {
        mockMvc.perform(get("/collections"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void testGetAllCollections_Returns200() throws Exception {
        MvcResult result = mockMvc.perform(get("/collections")
                        .header("Authorization", tokenFor("driver1", "DRIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("DISPATCHED");
    }

    @Test
    void testGetCollectionById_Success_Returns200() throws Exception {
        mockMvc.perform(get("/collections/1")
                        .header("Authorization", tokenFor("driver1", "DRIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collectionId").value(1));
    }

    @Test
    void testGetCollectionById_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/collections/9999")
                        .header("Authorization", tokenFor("admin", "ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Resource Not Found"));
    }

    @Test
    void testSchedulePickup_Success_Returns201() throws Exception {
        PickupRequest req = new PickupRequest(4L, 2L, "Scheduled promenade task");

        MvcResult result = mockMvc.perform(post("/collections/schedule")
                        .header("Authorization", tokenFor("admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.binId").value(4))
                .andExpect(jsonPath("$.driverId").value(2))
                .andExpect(jsonPath("$.status").value("DISPATCHED"))
                .andReturn();

        Long createdId = objectMapper.readTree(result.getResponse().getContentAsString()).get("collectionId").asLong();
        assertThat(createdId).isPositive();

        mockMvc.perform(delete("/collections/" + createdId)
                        .header("Authorization", tokenFor("driver1", "DRIVER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/collections/" + createdId)
                        .header("Authorization", tokenFor("admin", "ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void testSchedulePickup_DriverRole_Returns403() throws Exception {
        PickupRequest req = new PickupRequest(4L, 2L, "Unauthorized driver dispatch");

        mockMvc.perform(post("/collections/schedule")
                        .header("Authorization", tokenFor("driver1", "DRIVER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void testSchedulePickup_ValidationFailure_MissingBinId_Returns400() throws Exception {
        PickupRequest req = new PickupRequest(null, 2L, "Missing binId task");

        mockMvc.perform(post("/collections/schedule")
                        .header("Authorization", tokenFor("admin", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }

    @Test
    void testUpdateStatus_Returns200() throws Exception {
        mockMvc.perform(put("/collections/1/status")
                        .header("Authorization", tokenFor("driver1", "DRIVER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void testGetTasksByDriver_Returns200() throws Exception {
        mockMvc.perform(get("/collections/driver/2")
                        .header("Authorization", tokenFor("driver1", "DRIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void testUpdateStatus_MissingStatus_Returns400() throws Exception {
        mockMvc.perform(put("/collections/1/status")
                        .header("Authorization", tokenFor("driver1", "DRIVER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void testUpdateStatus_InvalidStatus_Returns400() throws Exception {
        mockMvc.perform(put("/collections/1/status")
                        .header("Authorization", tokenFor("driver1", "DRIVER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "UNKNOWN_STATE"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }
}
