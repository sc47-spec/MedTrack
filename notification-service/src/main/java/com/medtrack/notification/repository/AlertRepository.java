package com.medtrack.notification.repository;

import com.medtrack.notification.entity.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByStatus(String status);
    Optional<Alert> findByTypeAndDrugIdAndStatus(String type, Long drugId, String status);
}
