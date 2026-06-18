package com.medtrack.inventory.controller;

import com.medtrack.inventory.dto.DrugRequestDTO;
import com.medtrack.inventory.dto.DrugResponseDTO;
import com.medtrack.inventory.service.DrugService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/drugs")
@RequiredArgsConstructor
public class DrugController {

    private final DrugService drugService;

    @GetMapping
    @PreAuthorize("hasAnyRole('PHARMACIST','STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<List<DrugResponseDTO>> getAllDrugs() {
        return ResponseEntity.ok(drugService.getAllDrugs());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('PHARMACIST','STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<DrugResponseDTO> getDrugById(@PathVariable Long id) {
        return ResponseEntity.ok(drugService.getDrugById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<DrugResponseDTO> createDrug(@Valid @RequestBody DrugRequestDTO dto) {
        return new ResponseEntity<>(drugService.createDrug(dto), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<DrugResponseDTO> updateDrug(@PathVariable Long id, @Valid @RequestBody DrugRequestDTO dto) {
        return ResponseEntity.ok(drugService.updateDrug(id, dto));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> deleteDrug(@PathVariable Long id) {
        drugService.deleteDrug(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('STORE_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<List<DrugResponseDTO>> getLowStockDrugs() {
        return ResponseEntity.ok(drugService.getLowStockDrugs());
    }
}
