package com.ecoclean.bin.service;

import com.ecoclean.bin.client.CollectionServiceClient;
import com.ecoclean.bin.dto.BinCreateRequest;
import com.ecoclean.bin.dto.TelemetryRequest;
import com.ecoclean.bin.entity.Bin;
import com.ecoclean.bin.exception.BadRequestException;
import com.ecoclean.bin.repository.BinRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BinService {

    private static final double FULL_THRESHOLD = 80.0;

    private final BinRepository binRepository;
    private final CollectionServiceClient collectionServiceClient;

    public BinService(BinRepository binRepository) {
        this(binRepository, null);
    }

    @Autowired
    public BinService(BinRepository binRepository, CollectionServiceClient collectionServiceClient) {
        this.binRepository = binRepository;
        this.collectionServiceClient = collectionServiceClient;
    }

    @PostConstruct
    public void initSeedBins() {
        if (binRepository.count() == 0) {
            binRepository.save(Bin.builder()
                    .location("Central Park Plaza - Gate A")
                    .fillLevel(35.0)
                    .capacityLiters(240)
                    .latitude(40.785091)
                    .longitude(-73.968285)
                    .build());

            binRepository.save(Bin.builder()
                    .location("Downtown Metro Terminal")
                    .fillLevel(85.5) // Threshold > 80% (FULL)
                    .capacityLiters(360)
                    .latitude(40.758896)
                    .longitude(-73.985130)
                    .build());

            binRepository.save(Bin.builder()
                    .location("Tech District - Innovation Way")
                    .fillLevel(62.0) // ALERT
                    .capacityLiters(240)
                    .latitude(40.750504)
                    .longitude(-73.993439)
                    .build());

            binRepository.save(Bin.builder()
                    .location("Harbor Bay Promenade")
                    .fillLevel(91.0) // Threshold > 80% (FULL)
                    .capacityLiters(360)
                    .latitude(40.706086)
                    .longitude(-74.008851)
                    .build());

            binRepository.save(Bin.builder()
                    .location("University Campus Square")
                    .fillLevel(15.0)
                    .capacityLiters(180)
                    .latitude(40.729100)
                    .longitude(-73.996500)
                    .build());
        }
    }

    public List<Bin> getAllBins() {
        return binRepository.findAll();
    }

    public Bin getBinById(Long binId) {
        return binRepository.findById(binId)
            .orElseThrow(() -> new com.ecoclean.bin.exception.ResourceNotFoundException("Bin not found with ID: " + binId));
    }

    @Transactional
    public Bin createBin(BinCreateRequest request) {
        if (request == null || request.getLocation() == null || request.getLocation().isBlank()) {
            throw new BadRequestException("Bin location is required");
        }
        Bin bin = Bin.builder()
                .location(request.getLocation().trim())
                .fillLevel(request.getFillLevel() != null ? request.getFillLevel() : 0.0)
                .capacityLiters(request.getCapacityLiters() != null ? request.getCapacityLiters() : 240)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .build();
        return createBin(bin);
    }

    @Transactional
    public Bin createBin(Bin bin) {
        if (bin == null || bin.getLocation() == null || bin.getLocation().isBlank()) {
            throw new BadRequestException("Bin location is required");
        }
        if (bin.getFillLevel() == null) {
            bin.setFillLevel(0.0);
        } else if (bin.getFillLevel() < 0.0 || bin.getFillLevel() > 100.0) {
            throw new BadRequestException("Fill level must be between 0.0 and 100.0");
        }
        return binRepository.save(bin);
    }

    @Transactional
    public Bin updateTelemetry(Long binId, TelemetryRequest request) {
        Bin bin = getBinById(binId);
        bin.setFillLevel(request.getFillLevel());
        bin.setLastUpdated(LocalDateTime.now());
        Bin saved = binRepository.save(bin);
        if (saved.getFillLevel() != null && saved.getFillLevel() >= FULL_THRESHOLD && collectionServiceClient != null) {
            collectionServiceClient.requestAutomatedPickup(saved.getBinId(), saved.getFillLevel());
        }
        return saved;
    }

    public List<Bin> getOverflowingBins() {
        return binRepository.findByFillLevelGreaterThanEqual(80.0);
    }

    @Transactional
    public Bin emptyBin(Long binId) {
        Bin bin = getBinById(binId);
        bin.setFillLevel(0.0);
        bin.setStatus("NORMAL");
        bin.setLastUpdated(LocalDateTime.now());
        return binRepository.save(bin);
    }

    @Transactional
    public void deleteBin(Long binId) {
        Bin bin = getBinById(binId);
        binRepository.delete(bin);
    }
}

