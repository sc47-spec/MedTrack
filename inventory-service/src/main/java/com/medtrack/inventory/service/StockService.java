package com.medtrack.inventory.service;

import com.medtrack.inventory.dto.BatchRequestDTO;
import com.medtrack.inventory.dto.BatchResponseDTO;
import com.medtrack.inventory.entity.Batch;
import com.medtrack.inventory.entity.Drug;
import com.medtrack.inventory.entity.StockTransaction;
import com.medtrack.inventory.entity.TransactionType;
import com.medtrack.inventory.exception.DrugNotFoundException;
import com.medtrack.inventory.exception.InsufficientStockException;
import com.medtrack.inventory.repository.BatchRepository;
import com.medtrack.inventory.repository.DrugRepository;
import com.medtrack.inventory.repository.StockTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StockService {

    private final DrugRepository drugRepository;
    private final BatchRepository batchRepository;
    private final StockTransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<BatchResponseDTO> getAllBatches() {
        return batchRepository.findAll().stream()
                .map(this::convertToBatchResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<BatchResponseDTO> getExpiringBatches(int days) {
        LocalDate cutoffDate = LocalDate.now().plusDays(days);
        // Find batches expiring on or before cutoffDate that still have stock
        return batchRepository.findByExpiryDateLessThanEqualAndQuantityGreaterThan(cutoffDate, 0).stream()
                .map(this::convertToBatchResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public BatchResponseDTO addBatch(BatchRequestDTO dto) {
        Drug drug = drugRepository.findById(dto.getDrugId())
                .orElseThrow(() -> new DrugNotFoundException("Drug with ID " + dto.getDrugId() + " not found"));

        // Check if batch number already exists
        Optional<Batch> existingBatch = batchRepository.findByBatchNumber(dto.getBatchNumber());
        Batch batch;
        if (existingBatch.isPresent()) {
            batch = existingBatch.get();
            batch.setQuantity(batch.getQuantity() + dto.getQuantity());
        } else {
            batch = Batch.builder()
                    .drug(drug)
                    .quantity(dto.getQuantity())
                    .expiryDate(dto.getExpiryDate())
                    .batchNumber(dto.getBatchNumber())
                    .build();
        }

        Batch savedBatch = batchRepository.save(batch);

        // Record as an IN transaction
        StockTransaction tx = StockTransaction.builder()
                .drug(drug)
                .type(TransactionType.IN)
                .quantity(dto.getQuantity())
                .timestamp(LocalDateTime.now())
                .build();
        transactionRepository.save(tx);

        return convertToBatchResponseDTO(savedBatch);
    }

    @Transactional
    public BatchResponseDTO updateBatch(Long id, BatchRequestDTO dto) {
        Batch batch = batchRepository.findById(id)
                .orElseThrow(() -> new DrugNotFoundException("Batch with ID " + id + " not found"));

        Drug drug = drugRepository.findById(dto.getDrugId())
                .orElseThrow(() -> new DrugNotFoundException("Drug with ID " + dto.getDrugId() + " not found"));

        // Update details. Restocking/dispensing is handled by specific methods, but direct updates are supported for correction.
        batch.setDrug(drug);
        batch.setQuantity(dto.getQuantity());
        batch.setExpiryDate(dto.getExpiryDate());
        batch.setBatchNumber(dto.getBatchNumber());

        Batch savedBatch = batchRepository.save(batch);
        return convertToBatchResponseDTO(savedBatch);
    }

    @Transactional
    public void deleteBatch(Long id) {
        if (!batchRepository.existsById(id)) {
            throw new DrugNotFoundException("Batch with ID " + id + " not found");
        }
        batchRepository.deleteById(id);
    }

    @Transactional
    public void dispenseMedicine(Long drugId, int quantity) {
        Drug drug = drugRepository.findById(drugId)
                .orElseThrow(() -> new DrugNotFoundException("Drug with ID " + drugId + " not found"));

        // Validate total stock
        int totalAvailable = batchRepository.findByDrugId(drugId).stream()
                .mapToInt(Batch::getQuantity)
                .sum();

        if (totalAvailable < quantity) {
            throw new InsufficientStockException("Insufficient stock for drug: " + drug.getName() 
                    + ". Available: " + totalAvailable + ", Requested: " + quantity);
        }

        // FEFO: fetch active batches ordered by expiry date
        List<Batch> batches = batchRepository.findByDrugIdAndQuantityGreaterThanOrderByExpiryDateAsc(drugId, 0);

        int remainingToDispense = quantity;
        for (Batch batch : batches) {
            if (remainingToDispense <= 0) {
                break;
            }

            int batchStock = batch.getQuantity();
            int deduct = Math.min(remainingToDispense, batchStock);

            batch.setQuantity(batchStock - deduct);
            batchRepository.save(batch);

            remainingToDispense -= deduct;
        }

        // Log transaction (one row at drug level as requested)
        StockTransaction tx = StockTransaction.builder()
                .drug(drug)
                .type(TransactionType.OUT)
                .quantity(quantity)
                .timestamp(LocalDateTime.now())
                .build();
        transactionRepository.save(tx);
    }

    @Transactional
    public void restockMedicine(Long drugId, int quantity, String batchNumber, LocalDate expiryDate) {
        Drug drug = drugRepository.findById(drugId)
                .orElseThrow(() -> new DrugNotFoundException("Drug with ID " + drugId + " not found"));

        Optional<Batch> existingBatch = batchRepository.findByBatchNumber(batchNumber);
        Batch batch;
        if (existingBatch.isPresent()) {
            batch = existingBatch.get();
            batch.setQuantity(batch.getQuantity() + quantity);
        } else {
            batch = Batch.builder()
                    .drug(drug)
                    .quantity(quantity)
                    .expiryDate(expiryDate)
                    .batchNumber(batchNumber)
                    .build();
        }
        batchRepository.save(batch);

        // Record IN transaction
        StockTransaction tx = StockTransaction.builder()
                .drug(drug)
                .type(TransactionType.IN)
                .quantity(quantity)
                .timestamp(LocalDateTime.now())
                .build();
        transactionRepository.save(tx);
    }

    @Transactional(readOnly = true)
    public List<StockTransaction> getTransactionHistory() {
        return transactionRepository.findAll();
    }

    private BatchResponseDTO convertToBatchResponseDTO(Batch batch) {
        return BatchResponseDTO.builder()
                .id(batch.getId())
                .drugId(batch.getDrug().getId())
                .drugName(batch.getDrug().getName())
                .quantity(batch.getQuantity())
                .expiryDate(batch.getExpiryDate())
                .batchNumber(batch.getBatchNumber())
                .build();
    }
}
