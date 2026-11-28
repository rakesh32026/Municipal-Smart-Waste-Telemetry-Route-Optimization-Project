package com.ecoclean.collection.controller;

import com.ecoclean.collection.dto.PickupRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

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

    @Test
    void testGetAllCollections_Returns200() throws Exception {
        mockMvc.perform(get("/collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void testGetCollectionById_Success_Returns200() throws Exception {
        mockMvc.perform(get("/collections/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.collectionId").value(1));
    }

    @Test
    void testGetCollectionById_NotFound_Returns404() throws Exception {
        mockMvc.perform(get("/collections/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Resource Not Found"));
    }

    @Test
    void testSchedulePickup_Success_Returns200() throws Exception {
        PickupRequest req = new PickupRequest(4L, 2L, "Scheduled promenade task");

        mockMvc.perform(post("/collections/schedule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.binId").value(4))
                .andExpect(jsonPath("$.driverId").value(2))
                .andExpect(jsonPath("$.status").value("DISPATCHED"));
    }

    @Test
    void testSchedulePickup_ValidationFailure_MissingBinId_Returns400() throws Exception {
        PickupRequest req = new PickupRequest(null, 1L, "Missing binId task");

        mockMvc.perform(post("/collections/schedule")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"));
    }

    @Test
    void testUpdateStatus_Returns200() throws Exception {
        mockMvc.perform(put("/collections/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void testGetTasksByDriver_Returns200() throws Exception {
        mockMvc.perform(get("/collections/driver/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void testUpdateStatus_MissingStatus_Returns400() throws Exception {
        mockMvc.perform(put("/collections/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void testUpdateStatus_InvalidStatus_Returns400() throws Exception {
        mockMvc.perform(put("/collections/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "UNKNOWN_STATE"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }
}
