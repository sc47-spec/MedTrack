package com.medtrack.inventory.controller;

import com.medtrack.inventory.dto.BatchRequestDTO;
import com.medtrack.inventory.dto.DrugResponseDTO;
import com.medtrack.inventory.dto.StockRequestDTO;
import com.medtrack.inventory.entity.StockTransaction;
import com.medtrack.inventory.service.DrugService;
import com.medtrack.inventory.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;
    private final DrugService drugService;

    @PostMapping("/dispense")
    @PreAuthorize("hasAnyRole('PHARMACIST','STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<String> dispenseMedicine(@Valid @RequestBody StockRequestDTO dto) {
        stockService.dispenseMedicine(dto.getDrugId(), dto.getQuantity());
        return ResponseEntity.ok("Stock dispensed successfully");
    }

    @PostMapping("/restock")
    @PreAuthorize("hasAnyRole('STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<String> restockMedicine(@Valid @RequestBody BatchRequestDTO dto) {
        stockService.restockMedicine(dto.getDrugId(), dto.getQuantity(), dto.getBatchNumber(), dto.getExpiryDate());
        return ResponseEntity.ok("Stock restocked successfully");
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<StockTransaction>> getTransactionHistory() {
        return ResponseEntity.ok(stockService.getTransactionHistory());
    }

    @GetMapping("/levels")
    @PreAuthorize("hasAnyRole('PHARMACIST','STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<List<DrugResponseDTO>> getStockLevels() {
        return ResponseEntity.ok(drugService.getAllDrugs());
    }
}
