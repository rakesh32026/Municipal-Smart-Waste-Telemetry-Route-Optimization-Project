package com.ecoclean.collection.service;

import com.ecoclean.collection.client.BinServiceClient;
import com.ecoclean.collection.dto.PickupRequest;
import com.ecoclean.collection.entity.CollectionTask;
import com.ecoclean.collection.repository.CollectionRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CollectionService {

    private final CollectionRepository collectionRepository;
    private final BinServiceClient binServiceClient;

    public CollectionService(CollectionRepository collectionRepository, BinServiceClient binServiceClient) {
        this.collectionRepository = collectionRepository;
        this.binServiceClient = binServiceClient;
    }

    @PostConstruct
    public void initSeedCollections() {
        if (collectionRepository.count() == 0) {
            // Seed initial collection tasks for high-fill bins
            collectionRepository.save(CollectionTask.builder()
                    .binId(2L) // Downtown Metro Terminal (85.5%)
                    .driverId(1L) // Driver John
                    .status("DISPATCHED")
                    .notes("High urgency collection at metro terminal")
                    .build());

            collectionRepository.save(CollectionTask.builder()
                    .binId(4L) // Harbor Bay Promenade (91.0%)
                    .driverId(2L) // Driver Sarah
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
                .orElseThrow(() -> new RuntimeException("Collection task not found: " + collectionId));
    }

    public CollectionTask schedulePickup(PickupRequest request) {
        CollectionTask task = CollectionTask.builder()
                .binId(request.getBinId())
                .driverId(request.getDriverId())
                .status(request.getDriverId() != null ? "DISPATCHED" : "REQUESTED")
                .notes(request.getNotes() != null ? request.getNotes() : "Automated pickup request")
                .build();
        return collectionRepository.save(task);
    }

    public CollectionTask updateTaskStatus(Long collectionId, String status) {
        CollectionTask task = getCollectionById(collectionId);
        task.setStatus(status.toUpperCase());
        
        if ("COMPLETED".equalsIgnoreCase(status)) {
            task.setCompletedAt(LocalDateTime.now());
            // Trigger inter-service call to Bin Service to reset fill level
            binServiceClient.emptyBin(task.getBinId());
        }

        return collectionRepository.save(task);
    }

    public List<CollectionTask> getTasksByDriver(Long driverId) {
        return collectionRepository.findByDriverId(driverId);
    }

    public List<CollectionTask> getTasksByStatus(String status) {
        return collectionRepository.findByStatus(status.toUpperCase());
    }
}

