package com.ecoclean.collection.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "collections")
public class CollectionTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "collection_id")
    private Long collectionId;

    @Column(name = "bin_id", nullable = false)
    private Long binId;

    @Column(name = "driver_id")
    private Long driverId;

    @Column(nullable = false)
    private String status; // REQUESTED, DISPATCHED, IN_PROGRESS, COMPLETED, CANCELLED

    private String notes;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = "REQUESTED";
        }
    }

    public CollectionTask() {
    }

    public CollectionTask(Long collectionId, Long binId, Long driverId, String status, String notes, LocalDateTime createdAt, LocalDateTime completedAt) {
        this.collectionId = collectionId;
        this.binId = binId;
        this.driverId = driverId;
        this.status = status;
        this.notes = notes;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
    }

    public Long getCollectionId() {
        return collectionId;
    }
    public void setCollectionId(Long collectionId) {
        this.collectionId = collectionId;
    }
    public Long getBinId() {
        return binId;
    }
    public void setBinId(Long binId) {
        this.binId = binId;
    }
    public Long getDriverId() {
        return driverId;
    }
    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }
    public String getStatus() {
        return status;
    }
    public void setStatus(String status) {
        this.status = status;
    }
    public String getNotes() {
        return notes;
    }
    public void setNotes(String notes) {
        this.notes = notes;
    }
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public static CollectionTaskBuilder builder() {
        return new CollectionTaskBuilder();
    }

    public static class CollectionTaskBuilder {
        private Long collectionId;
        private Long binId;
        private Long driverId;
        private String status;
        private String notes;
        private LocalDateTime createdAt;
        private LocalDateTime completedAt;

        public CollectionTaskBuilder collectionId(Long collectionId) {
            this.collectionId = collectionId;
            return this;
        }
        public CollectionTaskBuilder binId(Long binId) {
            this.binId = binId;
            return this;
        }
        public CollectionTaskBuilder driverId(Long driverId) {
            this.driverId = driverId;
            return this;
        }
        public CollectionTaskBuilder status(String status) {
            this.status = status;
            return this;
        }
        public CollectionTaskBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }
        public CollectionTaskBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }
        public CollectionTaskBuilder completedAt(LocalDateTime completedAt) {
            this.completedAt = completedAt;
            return this;
        }
        public CollectionTask build() {
            return new CollectionTask(collectionId, binId, driverId, status, notes, createdAt, completedAt);
        }
    }
}
