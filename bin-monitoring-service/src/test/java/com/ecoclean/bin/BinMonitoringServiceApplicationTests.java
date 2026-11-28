package com.ecoclean.bin;

import com.ecoclean.bin.dto.TelemetryRequest;
import com.ecoclean.bin.entity.Bin;
import com.ecoclean.bin.exception.ResourceNotFoundException;
import com.ecoclean.bin.service.BinService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

@SpringBootTest
@ActiveProfiles("test")
class BinMonitoringServiceApplicationTests {

    @Autowired
    private BinService binService;

    @Test
    void contextLoads() {
        Assertions.assertNotNull(binService);
    }

    @Test
    void testSeededBins() {
        List<Bin> bins = binService.getAllBins();
        Assertions.assertTrue(bins.size() >= 5);
    }

    @Test
    void testTelemetryThresholdAlertTrigger_Full() {
        Bin bin = binService.updateTelemetry(1L, new TelemetryRequest(88.0, 95.0, "Test alert full"));
        Assertions.assertEquals(88.0, bin.getFillLevel());
        Assertions.assertEquals("FULL", bin.getStatus());
    }

    @Test
    void testTelemetryThresholdAlertTrigger_Alert() {
        Bin bin = binService.updateTelemetry(3L, new TelemetryRequest(65.0, 90.0, "Test alert threshold"));
        Assertions.assertEquals(65.0, bin.getFillLevel());
        Assertions.assertEquals("ALERT", bin.getStatus());
    }

    @Test
    void testTelemetryThresholdAlertTrigger_Normal() {
        Bin bin = binService.updateTelemetry(5L, new TelemetryRequest(30.0, 99.0, "Normal status"));
        Assertions.assertEquals(30.0, bin.getFillLevel());
        Assertions.assertEquals("NORMAL", bin.getStatus());
    }

    @Test
    void testEmptyBin() {
        Bin emptied = binService.emptyBin(1L);
        Assertions.assertEquals(0.0, emptied.getFillLevel());
        Assertions.assertEquals("NORMAL", emptied.getStatus());
    }

    @Test
    void testGetBinById_NotFound_ThrowsResourceNotFoundException() {
        Assertions.assertThrows(ResourceNotFoundException.class, () -> binService.getBinById(9999L));
    }

    @Test
    void testGetOverflowingBins() {
        binService.updateTelemetry(2L, new TelemetryRequest(90.0, 80.0, "Overflowing"));
        List<Bin> overflowing = binService.getOverflowingBins();
        Assertions.assertFalse(overflowing.isEmpty());
        Assertions.assertTrue(overflowing.stream().allMatch(b -> b.getFillLevel() >= 80.0));
    }

    @Test
    void testCreateBin() {
        Bin newBin = Bin.builder()
                .location("Test Innovation Park")
                .fillLevel(25.0)
                .capacityLiters(240)
                .latitude(40.7128)
                .longitude(-74.0060)
                .build();

        Bin saved = binService.createBin(newBin);
        Assertions.assertNotNull(saved.getBinId());
        Assertions.assertEquals("Test Innovation Park", saved.getLocation());
        Assertions.assertEquals("NORMAL", saved.getStatus());
    }
}
