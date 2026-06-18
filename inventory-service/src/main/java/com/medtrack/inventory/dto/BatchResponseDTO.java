package com.medtrack.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BatchResponseDTO {
    private Long id;
    private Long drugId;
    private String drugName;
    private int quantity;
    private LocalDate expiryDate;
    private String batchNumber;
}
