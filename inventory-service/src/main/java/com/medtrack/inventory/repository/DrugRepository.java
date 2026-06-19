package com.medtrack.inventory.repository;

import com.medtrack.inventory.entity.Drug;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DrugRepository extends JpaRepository<Drug, Long> {

    @Query("""
        SELECT d
        FROM Drug d
        WHERE EXISTS (
            SELECT 1
            FROM Batch b
            WHERE b.drug = d
        )
        AND (
            SELECT COALESCE(SUM(b2.quantity), 0)
            FROM Batch b2
            WHERE b2.drug = d
        ) < d.minStockLevel
        """)
    List<Drug> findLowStockDrugs();
}