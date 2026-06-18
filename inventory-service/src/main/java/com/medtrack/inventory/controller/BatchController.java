package com.medtrack.inventory.controller;

import com.medtrack.inventory.dto.BatchRequestDTO;
import com.medtrack.inventory.dto.BatchResponseDTO;
import com.medtrack.inventory.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/batches")
@RequiredArgsConstructor
public class BatchController {

    private final StockService stockService;

    @GetMapping
    @PreAuthorize("hasAnyRole('PHARMACIST','STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<List<BatchResponseDTO>> getAllBatches() {
        return ResponseEntity.ok(stockService.getAllBatches());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<BatchResponseDTO> addBatch(@Valid @RequestBody BatchRequestDTO dto) {
        return new ResponseEntity<>(stockService.addBatch(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<BatchResponseDTO> updateBatch(@PathVariable Long id, @Valid @RequestBody BatchRequestDTO dto) {
        return ResponseEntity.ok(stockService.updateBatch(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<Void> deleteBatch(@PathVariable Long id) {
        stockService.deleteBatch(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/expiring")
    @PreAuthorize("hasAnyRole('PHARMACIST','STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<List<BatchResponseDTO>> getExpiringBatches(@RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(stockService.getExpiringBatches(days));
    }
}
