package com.medtrack.inventory.repository;

import com.medtrack.inventory.entity.Batch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

import java.util.Optional;

public interface BatchRepository extends JpaRepository<Batch, Long> {
    List<Batch> findByDrugIdAndQuantityGreaterThanOrderByExpiryDateAsc(Long drugId, int quantity);
    List<Batch> findByExpiryDateLessThanEqualAndQuantityGreaterThan(LocalDate date, int quantity);
    List<Batch> findByDrugId(Long drugId);
    Optional<Batch> findByBatchNumber(String batchNumber);
}
