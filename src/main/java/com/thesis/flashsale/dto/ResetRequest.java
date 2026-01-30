package com.thesis.flashsale.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for stock reset requests.
 * Used by admin endpoint to reset product stock between test runs.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResetRequest {

    /**
     * Product ID to reset
     */
    @NotNull(message = "Product ID is required")
    @JsonProperty("productId")
    private Long productId;

    /**
     * New stock value
     */
    @NotNull(message = "Stock is required")
    @PositiveOrZero(message = "Stock must be non-negative")
    @JsonProperty("stock")
    private Integer stock;
}