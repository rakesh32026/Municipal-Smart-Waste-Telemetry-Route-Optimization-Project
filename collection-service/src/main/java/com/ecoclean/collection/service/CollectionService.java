package com.ecoclean.collection.service;

import com.ecoclean.collection.client.BinServiceClient;
import com.ecoclean.collection.dto.PickupRequest;
import com.ecoclean.collection.entity.CollectionTask;
import com.ecoclean.collection.exception.BadRequestException;
import com.ecoclean.collection.repository.CollectionRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class CollectionService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "REQUESTED", "DISPATCHED", "IN_PROGRESS", "COMPLETED", "CANCELLED");

    private final CollectionRepository collectionRepository;
    private final BinServiceClient binServiceClient;

    public CollectionService(CollectionRepository collectionRepository, BinServiceClient binServiceClient) {
        this.collectionRepository = collectionRepository;
        this.binServiceClient = binServiceClient;
    }

    @PostConstruct
    public void initSeedCollections() {
        if (collectionRepository.count() == 0) {
            // Seed initial collection tasks aligned with auth-service driver IDs
            // (driver1=2, driver2=3)
            collectionRepository.save(CollectionTask.builder()
                    .binId(2L) // Downtown Metro Terminal (85.5%)
                    .driverId(2L) // driver1 - John EcoDriver
                    .status("DISPATCHED")
                    .notes("High urgency collection at metro terminal")
                    .build());

            collectionRepository.save(CollectionTask.builder()
                    .binId(4L) // Harbor Bay Promenade (91.0%)
                    .driverId(3L) // driver2 - Sarah CleanRoute
                    .status("REQUESTED")
                    .notes("Promenade overflow warning")
                    .build());
        }
    }

    public List<CollectionTask> getAllCollections() {
        return collectionRepository.findAll();
    }

    public CollectionTask getCollectionById(Long collectionId) {
        return collectionRepository.findById(collectionId)
                .orElseThrow(() -> new com.ecoclean.collection.exception.ResourceNotFoundException(
                        "Collection task not found: " + collectionId));
    }

    @Transactional
    public CollectionTask schedulePickup(PickupRequest request) {
        CollectionTask task = CollectionTask.builder()
                .binId(request.getBinId())
                .driverId(request.getDriverId())
                .status(request.getDriverId() != null ? "DISPATCHED" : "REQUESTED")
                .notes(request.getNotes() != null ? request.getNotes() : "Automated pickup request")
                .build();
        return collectionRepository.save(task);
    }

    @Transactional
    public CollectionTask updateTaskStatus(Long collectionId, String status) {
        if (status == null || status.isBlank()) {
            throw new BadRequestException("Task status is required");
        }
        String normalized = status.trim().toUpperCase();
        if (!VALID_STATUSES.contains(normalized)) {
            throw new BadRequestException("Invalid task status: " + status);
        }

        CollectionTask task = getCollectionById(collectionId);
        task.setStatus(normalized);

        if ("COMPLETED".equals(normalized)) {
            task.setCompletedAt(LocalDateTime.now());
            // Trigger inter-service call to Bin Service to reset fill level
            binServiceClient.emptyBin(task.getBinId());
        }

        return collectionRepository.save(task);
    }

    @Transactional
    public void deleteCollection(Long collectionId) {
        CollectionTask task = getCollectionById(collectionId);
        collectionRepository.delete(task);
    }

    public List<CollectionTask> getTasksByDriver(Long driverId) {
        return collectionRepository.findByDriverId(driverId);
    }

    public List<CollectionTask> getTasksByStatus(String status) {
        return collectionRepository.findByStatus(status.toUpperCase());
    }
}
