package com.medtrack.inventory.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DrugResponseDTO {
    private Long id;
    private String name;
    private String category;
    private String manufacturer;
    private int minStockLevel;
    private int totalQuantity;
}
