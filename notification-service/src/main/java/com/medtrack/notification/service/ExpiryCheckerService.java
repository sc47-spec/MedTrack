package com.medtrack.notification.service;

import com.medtrack.notification.client.InventoryClient;
import com.medtrack.notification.dto.BatchResponseDTO;
import com.medtrack.notification.dto.DrugResponseDTO;
import com.medtrack.notification.entity.Alert;
import com.medtrack.notification.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpiryCheckerService {

    private final InventoryClient inventoryClient;
    private final AlertRepository alertRepository;

    @Transactional
    public void checkForExpiryAndLowStock() {
        log.info("Running scheduled check for drug expiry and low-stock levels...");

        // 1. Expiry Check (Check batches expiring in next 30 days)
        try {
            List<BatchResponseDTO> expiringBatches = inventoryClient.getExpiringBatches(30);
            for (BatchResponseDTO batch : expiringBatches) {
                // Deduplicate check
                Optional<Alert> existing = alertRepository.findByTypeAndDrugIdAndStatus("EXPIRY", batch.getDrugId(), "PENDING");
                if (existing.isEmpty()) {
                    String message = String.format("Drug '%s' (Batch '%s') is expiring soon on %s. Remaining: %d units.",
                            batch.getDrugName(), batch.getBatchNumber(), batch.getExpiryDate(), batch.getQuantity());

                    Alert alert = Alert.builder()
                            .type("EXPIRY")
                            .drugId(batch.getDrugId())
                            .message(message)
                            .status("PENDING")
                            .createdAt(LocalDateTime.now())
                            .build();

                    alertRepository.save(alert);
                    log.warn("Generated EXPIRY alert for drug: {}", batch.getDrugName());
                }
            }
        } catch (Exception e) {
            log.error("Error fetching expiring batches from Inventory Service: {}", e.getMessage());
        }

        // 2. Low Stock Check
        try {
            List<DrugResponseDTO> lowStockDrugs = inventoryClient.getLowStockDrugs();
            for (DrugResponseDTO drug : lowStockDrugs) {
                Optional<Alert> existing = alertRepository.findByTypeAndDrugIdAndStatus("RESTOCK", drug.getId(), "PENDING");
                if (existing.isEmpty()) {
                    String message = String.format("Restock alert: Drug '%s' is low on stock. Current: %d units, Minimum level: %d units.",
                            drug.getName(), drug.getTotalQuantity(), drug.getMinStockLevel());

                    Alert alert = Alert.builder()
                            .type("RESTOCK")
                            .drugId(drug.getId())
                            .message(message)
                            .status("PENDING")
                            .createdAt(LocalDateTime.now())
                            .build();

                    alertRepository.save(alert);
                    log.warn("Generated RESTOCK alert for drug: {}", drug.getName());
                }
            }
        } catch (Exception e) {
            log.error("Error fetching low-stock drugs from Inventory Service: {}", e.getMessage());
        }
    }
}
