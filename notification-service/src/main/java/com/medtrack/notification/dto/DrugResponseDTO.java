package com.medtrack.notification.dto;

import lombok.Data;

@Data
public class DrugResponseDTO {
    private Long id;
    private String name;
    private String category;
    private String manufacturer;
    private int minStockLevel;
    private int totalQuantity;
}
