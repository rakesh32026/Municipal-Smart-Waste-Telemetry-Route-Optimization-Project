package com.ecoclean.bin.controller;

import com.ecoclean.bin.dto.TelemetryRequest;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BinControllerTest {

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
        void testGetAllBins_Unauthenticated_Returns401() throws Exception {
                mockMvc.perform(get("/bins"))
                                .andExpect(status().isUnauthorized())
                                .andExpect(jsonPath("$.error").value("Unauthorized"));
        }

        @Test
        void testGetAllBins_Returns200() throws Exception {
                MvcResult result = mockMvc.perform(get("/bins")
                                .header("Authorization", tokenFor("driver1", "DRIVER")))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$").isArray())
                                .andReturn();

                assertThat(result.getResponse().getContentAsString()).contains("Central Park Plaza");
        }

        @Test
        void testGetBinById_Success_Returns200() throws Exception {
                mockMvc.perform(get("/bins/1")
                                .header("Authorization", tokenFor("driver1", "DRIVER")))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.binId").value(1));
        }

        @Test
        void testGetBinById_NotFound_Returns404() throws Exception {
                mockMvc.perform(get("/bins/9999")
                                .header("Authorization", tokenFor("admin", "ADMIN")))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.error").value("Resource Not Found"));
        }

        @Test
        void testUpdateTelemetry_Success_Returns200() throws Exception {
                TelemetryRequest req = new TelemetryRequest(85.0, 95.0, "High fill telemetry");

                mockMvc.perform(post("/bins/1/telemetry")
                                .header("Authorization", tokenFor("driver1", "DRIVER"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.fillLevel").value(85.0))
                                .andExpect(jsonPath("$.status").value("FULL"));
        }

        @Test
        void testUpdateTelemetry_ValidationFailure_ExcessiveFillLevel_Returns400() throws Exception {
                TelemetryRequest req = new TelemetryRequest(150.0, 95.0, "Invalid telemetry");

                mockMvc.perform(post("/bins/1/telemetry")
                                .header("Authorization", tokenFor("driver1", "DRIVER"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").value("Validation Error"));
        }

        @Test
        void testEmptyBin_Returns200() throws Exception {
                mockMvc.perform(put("/bins/1/empty")
                                .header("Authorization", tokenFor("driver1", "DRIVER")))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.fillLevel").value(0.0))
                                .andExpect(jsonPath("$.status").value("NORMAL"));
        }

        @Test
        void testCreateBin_BlankLocation_Returns400() throws Exception {
                mockMvc.perform(post("/bins")
                                .header("Authorization", tokenFor("admin", "ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"location\":\"  \",\"fillLevel\":10.0}"))
                                .andExpect(status().isBadRequest())
                                .andExpect(jsonPath("$.error").value("Validation Error"));
        }

        @Test
        void testCreateBin_DriverRole_Returns403() throws Exception {
                mockMvc.perform(post("/bins")
                                .header("Authorization", tokenFor("driver1", "DRIVER"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"location\":\"Unauthorized Bin\",\"fillLevel\":10.0}"))
                                .andExpect(status().isForbidden())
                                .andExpect(jsonPath("$.error").value("Forbidden"));
        }

        @Test
        void testCreateBin_And_DeleteBin_AdminRole() throws Exception {
                MvcResult createResult = mockMvc.perform(post("/bins")
                                .header("Authorization", tokenFor("admin", "ADMIN"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"location\":\"City Hall Plaza\",\"fillLevel\":15.0,\"capacityLiters\":240}"))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.location").value("City Hall Plaza"))
                                .andExpect(jsonPath("$.status").value("NORMAL"))
                                .andReturn();

                Long createdId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("binId")
                                .asLong();
                assertThat(createdId).isPositive();

                mockMvc.perform(delete("/bins/" + createdId)
                                .header("Authorization", tokenFor("driver1", "DRIVER")))
                                .andExpect(status().isForbidden());

                mockMvc.perform(delete("/bins/" + createdId)
                                .header("Authorization", tokenFor("admin", "ADMIN")))
                                .andExpect(status().isNoContent());

                mockMvc.perform(get("/bins/" + createdId)
                                .header("Authorization", tokenFor("admin", "ADMIN")))
                                .andExpect(status().isNotFound());
        }
}
