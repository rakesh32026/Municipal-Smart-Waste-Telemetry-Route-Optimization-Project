package com.ecoclean.bin.controller;

import com.ecoclean.bin.dto.BinCreateRequest;
import com.ecoclean.bin.dto.TelemetryRequest;
import com.ecoclean.bin.entity.Bin;
import com.ecoclean.bin.service.BinService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/bins")
@CrossOrigin(origins = "*")
public class BinController {

    private final BinService binService;

    public BinController(BinService binService) {
        this.binService = binService;
    }

    @GetMapping
    public ResponseEntity<List<Bin>> getAllBins() {
        return ResponseEntity.ok(binService.getAllBins());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Bin> getBinById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(binService.getBinById(id));
    }

    @PostMapping
    public ResponseEntity<Bin> createBin(@jakarta.validation.Valid @RequestBody BinCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(binService.createBin(request));
    }

    @PostMapping("/{id}/telemetry")
    public ResponseEntity<Bin> updateTelemetry(@PathVariable("id") Long id,
                                               @jakarta.validation.Valid @RequestBody TelemetryRequest request) {
        return ResponseEntity.ok(binService.updateTelemetry(id, request));
    }

    @GetMapping("/overflowing")
    public ResponseEntity<List<Bin>> getOverflowingBins() {
        return ResponseEntity.ok(binService.getOverflowingBins());
    }

    @PutMapping("/{id}/empty")
    public ResponseEntity<Bin> emptyBin(@PathVariable("id") Long id) {
        return ResponseEntity.ok(binService.emptyBin(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBin(@PathVariable("id") Long id) {
        binService.deleteBin(id);
        return ResponseEntity.noContent().build();
    }
}

