package com.ecoclean.bin.service;

import com.ecoclean.bin.dto.TelemetryRequest;
import com.ecoclean.bin.entity.Bin;
import com.ecoclean.bin.repository.BinRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BinService {

    private final BinRepository binRepository;

    public BinService(BinRepository binRepository) {
        this.binRepository = binRepository;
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
                .orElseThrow(() -> new RuntimeException("Bin not found with ID: " + binId));
    }

    public Bin createBin(Bin bin) {
        if (bin.getFillLevel() == null) {
            bin.setFillLevel(0.0);
        }
        return binRepository.save(bin);
    }

    public Bin updateTelemetry(Long binId, TelemetryRequest request) {
        Bin bin = getBinById(binId);
        bin.setFillLevel(request.getFillLevel());
        bin.setLastUpdated(LocalDateTime.now());
        return binRepository.save(bin);
    }

    public List<Bin> getOverflowingBins() {
        return binRepository.findByFillLevelGreaterThanEqual(80.0);
    }

    public Bin emptyBin(Long binId) {
        Bin bin = getBinById(binId);
        bin.setFillLevel(0.0);
        bin.setStatus("NORMAL");
        bin.setLastUpdated(LocalDateTime.now());
        return binRepository.save(bin);
    }
}

