package com.medtrack.notification.controller;

import com.medtrack.notification.entity.Alert;
import com.medtrack.notification.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping
    public ResponseEntity<List<Alert>> getPendingAlerts() {
        return ResponseEntity.ok(alertService.getPendingAlerts());
    }

    @PutMapping("/{id}/dismiss")
    public ResponseEntity<Alert> dismissAlert(@PathVariable Long id) {
        return ResponseEntity.ok(alertService.dismissAlert(id));
    }
}
