package com.medtrack.notification.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class BatchResponseDTO {
    private Long id;
    private Long drugId;
    private String drugName;
    private int quantity;
    private LocalDate expiryDate;
    private String batchNumber;
}
