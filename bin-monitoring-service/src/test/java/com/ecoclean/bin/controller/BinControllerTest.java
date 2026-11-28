package com.ecoclean.bin.controller;

import com.ecoclean.bin.dto.TelemetryRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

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

    @Test
    void testGetAllBins_Returns200() throws Exception {
        mockMvc.perform(get("/bins"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void testGetBinById_Success_Returns200() throws Exception {
        mockMvc.perform(get("/bins/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.binId").value(1));
    }

    @Test
    void testGetBinById_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/bins/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Resource Not Found"));
    }

    @Test
    void testUpdateTelemetry_Success_Returns200() throws Exception {
        TelemetryRequest req = new TelemetryRequest(85.0, 95.0, "High fill telemetry");

        mockMvc.perform(post("/bins/1/telemetry")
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
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }

    @Test
    void testEmptyBin_Returns200() throws Exception {
        mockMvc.perform(put("/bins/1/empty"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fillLevel").value(0.0))
                .andExpect(jsonPath("$.status").value("NORMAL"));
    }

    @Test
    void testCreateBin_BlankLocation_Returns400() throws Exception {
        mockMvc.perform(post("/bins")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"location\":\"  \",\"fillLevel\":10.0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }
}
