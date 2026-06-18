package com.medtrack.notification.service;

import com.medtrack.notification.entity.Alert;
import com.medtrack.notification.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;

    @Transactional(readOnly = true)
    public List<Alert> getPendingAlerts() {
        return alertRepository.findByStatus("PENDING");
    }

    @Transactional
    public Alert dismissAlert(Long id) {
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Alert with ID " + id + " not found"));
        alert.setStatus("DISMISSED");
        return alertRepository.save(alert);
    }
}
