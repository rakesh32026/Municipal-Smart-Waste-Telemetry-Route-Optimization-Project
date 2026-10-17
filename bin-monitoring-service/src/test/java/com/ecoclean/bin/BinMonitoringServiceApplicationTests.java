package com.ecoclean.bin;

import com.ecoclean.bin.dto.TelemetryRequest;
import com.ecoclean.bin.entity.Bin;
import com.ecoclean.bin.service.BinService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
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
    void testTelemetryThresholdAlertTrigger() {
        Bin bin = binService.updateTelemetry(1L, new TelemetryRequest(88.0, 95.0, "Test alert"));
        Assertions.assertEquals(88.0, bin.getFillLevel());
        Assertions.assertEquals("FULL", bin.getStatus());
    }

    @Test
    void testEmptyBin() {
        Bin emptied = binService.emptyBin(1L);
        Assertions.assertEquals(0.0, emptied.getFillLevel());
        Assertions.assertEquals("NORMAL", emptied.getStatus());
    }
}

