package com.thesis.flashsale.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for incoming order creation requests.
 * Contains validation annotations to ensure data integrity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderRequest {

    /**
     * ID of the product to order
     */
    @NotNull(message = "Product ID is required")
    @JsonProperty("productId")
    private Long productId;

    /**
     * ID of the user placing the order
     */
    @NotNull(message = "User ID is required")
    @JsonProperty("userId")
    private String userId;

    /**
     * Quantity to order
     */
    @Positive(message = "Quantity must be positive")
    @JsonProperty("quantity")
    private Integer quantity;

    /**
     * Concurrency control strategy to use
     */
    @NotNull(message = "Strategy is required")
    @JsonProperty("strategy")
    private Strategy strategy;

    /**
     * Enum defining available concurrency strategies
     */
    public enum Strategy {
        NO_LOCK,      // No concurrency control (baseline)
        OPTIMISTIC,   // Optimistic locking with version check
        REDIS         // Redis atomic operations
    }
}