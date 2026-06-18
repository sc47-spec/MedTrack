package com.medtrack.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StockRequestDTO {
    @NotNull(message = "Drug ID is required")
    private Long drugId;

    @Min(value = 1, message = "Quantity must be at least 1")
    private int quantity;
}
