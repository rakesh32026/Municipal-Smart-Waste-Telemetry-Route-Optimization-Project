package com.ecoclean.collection;

import com.ecoclean.collection.dto.PickupRequest;
import com.ecoclean.collection.entity.CollectionTask;
import com.ecoclean.collection.service.CollectionService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

@SpringBootTest
class CollectionServiceApplicationTests {

    @Autowired
    private CollectionService collectionService;

    @Test
    void contextLoads() {
        Assertions.assertNotNull(collectionService);
    }

    @Test
    void testSchedulePickup() {
        CollectionTask task = collectionService.schedulePickup(new PickupRequest(3L, 1L, "Scheduled test pickup"));
        Assertions.assertNotNull(task);
        Assertions.assertEquals(3L, task.getBinId());
        Assertions.assertEquals(1L, task.getDriverId());
        Assertions.assertEquals("DISPATCHED", task.getStatus());
    }

    @Test
    void testUpdateTaskStatus() {
        CollectionTask scheduled = collectionService.schedulePickup(new PickupRequest(1L, 2L, "Test pickup"));
        CollectionTask updated = collectionService.updateTaskStatus(scheduled.getCollectionId(), "IN_PROGRESS");
        Assertions.assertEquals("IN_PROGRESS", updated.getStatus());
    }
}

