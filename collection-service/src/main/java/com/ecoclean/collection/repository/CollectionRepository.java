package com.ecoclean.collection.repository;

import com.ecoclean.collection.entity.CollectionTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CollectionRepository extends JpaRepository<CollectionTask, Long> {
    List<CollectionTask> findByDriverId(Long driverId);
    List<CollectionTask> findByStatus(String status);
    List<CollectionTask> findByBinId(Long binId);
}

