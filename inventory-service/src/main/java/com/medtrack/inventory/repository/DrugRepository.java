package com.medtrack.inventory.repository;

import com.medtrack.inventory.entity.Drug;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface DrugRepository extends JpaRepository<Drug, Long> {
    @Query("SELECT d FROM Drug d WHERE (SELECT COALESCE(SUM(b.quantity), 0) FROM Batch b WHERE b.drug = d) < d.minStockLevel")
    List<Drug> findLowStockDrugs();
}
