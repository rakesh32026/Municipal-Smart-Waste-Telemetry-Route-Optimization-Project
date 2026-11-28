package com.ecoclean.collection;

import com.ecoclean.collection.dto.PickupRequest;
import com.ecoclean.collection.entity.CollectionTask;
import com.ecoclean.collection.exception.ResourceNotFoundException;
import com.ecoclean.collection.service.CollectionService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

@SpringBootTest
@ActiveProfiles("test")
class CollectionServiceApplicationTests {

    @Autowired
    private CollectionService collectionService;

    @Test
    void contextLoads() {
        Assertions.assertNotNull(collectionService);
    }

    @Test
    void testSchedulePickup_Dispatched() {
        CollectionTask task = collectionService.schedulePickup(new PickupRequest(3L, 1L, "Scheduled test pickup"));
        Assertions.assertNotNull(task);
        Assertions.assertEquals(3L, task.getBinId());
        Assertions.assertEquals(1L, task.getDriverId());
        Assertions.assertEquals("DISPATCHED", task.getStatus());
    }

    @Test
    void testSchedulePickup_RequestedWhenDriverNull() {
        CollectionTask task = collectionService.schedulePickup(new PickupRequest(5L, null, "Awaiting driver assignment"));
        Assertions.assertNotNull(task);
        Assertions.assertEquals(5L, task.getBinId());
        Assertions.assertNull(task.getDriverId());
        Assertions.assertEquals("REQUESTED", task.getStatus());
    }

    @Test
    void testUpdateTaskStatus() {
        CollectionTask scheduled = collectionService.schedulePickup(new PickupRequest(1L, 2L, "Test pickup"));
        CollectionTask updated = collectionService.updateTaskStatus(scheduled.getCollectionId(), "IN_PROGRESS");
        Assertions.assertEquals("IN_PROGRESS", updated.getStatus());
    }

    @Test
    void testUpdateTaskStatus_Completed() {
        CollectionTask scheduled = collectionService.schedulePickup(new PickupRequest(2L, 1L, "Completing test"));
        CollectionTask completed = collectionService.updateTaskStatus(scheduled.getCollectionId(), "COMPLETED");
        Assertions.assertEquals("COMPLETED", completed.getStatus());
        Assertions.assertNotNull(completed.getCompletedAt());
    }

    @Test
    void testGetCollectionById_NotFound_ThrowsResourceNotFoundException() {
        Assertions.assertThrows(ResourceNotFoundException.class, () -> collectionService.getCollectionById(9999L));
    }

    @Test
    void testGetTasksByDriver() {
        List<CollectionTask> tasks = collectionService.getTasksByDriver(1L);
        Assertions.assertNotNull(tasks);
        Assertions.assertTrue(tasks.stream().allMatch(t -> Long.valueOf(1L).equals(t.getDriverId())));
    }

    @Test
    void testGetTasksByStatus() {
        List<CollectionTask> tasks = collectionService.getTasksByStatus("DISPATCHED");
        Assertions.assertNotNull(tasks);
        Assertions.assertTrue(tasks.stream().allMatch(t -> "DISPATCHED".equalsIgnoreCase(t.getStatus())));
    }
}
