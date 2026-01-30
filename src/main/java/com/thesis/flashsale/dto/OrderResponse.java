package com.thesis.flashsale.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Data Transfer Object for order creation responses.
 * Uses builder pattern for flexible object construction.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrderResponse {

    /**
     * Generated order ID (null if failed)
     */
    private Long orderId;

    /**
     * Product ID from request
     */
    private Long productId;

    /**
     * User ID from request
     */
    private String userId;

    /**
     * Quantity from request
     */
    private Integer quantity;

    /**
     * Status: SUCCESS, OUT_OF_STOCK, or CONFLICT
     */
    private String status;

    /**
     * Error or success message
     */
    private String message;

    /**
     * Response timestamp
     */
    private LocalDateTime timestamp;

    /**
     * Factory method for successful order creation
     *
     * @param orderId Generated order ID
     * @return OrderResponse with success status
     */
    public static OrderResponse success(Long orderId) {
        return OrderResponse.builder()
                .orderId(orderId)
                .status("SUCCESS")
                .message("Order created successfully")
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Factory method for failed order creation
     *
     * @param status Error status code
     * @param message Error message
     * @return OrderResponse with failure status
     */
    public static OrderResponse failure(String status, String message) {
        return OrderResponse.builder()
                .status(status)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }
}