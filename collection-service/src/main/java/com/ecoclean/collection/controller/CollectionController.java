package com.ecoclean.collection.controller;

import com.ecoclean.collection.dto.PickupRequest;
import com.ecoclean.collection.entity.CollectionTask;
import com.ecoclean.collection.service.CollectionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/collections")
@CrossOrigin(origins = "*")
public class CollectionController {

    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @GetMapping
    public ResponseEntity<List<CollectionTask>> getAllCollections() {
        return ResponseEntity.ok(collectionService.getAllCollections());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CollectionTask> getCollectionById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(collectionService.getCollectionById(id));
    }

    @PostMapping("/schedule")
    public ResponseEntity<CollectionTask> schedulePickup(@jakarta.validation.Valid @RequestBody PickupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(collectionService.schedulePickup(request));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<CollectionTask> updateStatus(@PathVariable("id") Long id,
                                                      @RequestBody Map<String, String> body) {
        String status = body.get("status");
        return ResponseEntity.ok(collectionService.updateTaskStatus(id, status));
    }

    @GetMapping("/driver/{driverId}")
    public ResponseEntity<List<CollectionTask>> getTasksByDriver(@PathVariable("driverId") Long driverId) {
        return ResponseEntity.ok(collectionService.getTasksByDriver(driverId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCollection(@PathVariable("id") Long id) {
        collectionService.deleteCollection(id);
        return ResponseEntity.noContent().build();
    }
}

