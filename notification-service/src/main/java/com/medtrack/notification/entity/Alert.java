package com.medtrack.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "alerts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Alert {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String type; // EXPIRY or RESTOCK

    @Column(name = "drug_id", nullable = false)
    private Long drugId;

    @Column(nullable = false)
    private String message;

    @Column(nullable = false)
    private String status; // PENDING or DISMISSED

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
