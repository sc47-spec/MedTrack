package com.medtrack.inventory.repository;

import com.medtrack.inventory.entity.StockTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {
    List<StockTransaction> findByDrugId(Long drugId);
}
