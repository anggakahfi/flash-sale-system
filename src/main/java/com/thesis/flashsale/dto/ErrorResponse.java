package com.thesis.flashsale.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Standard error response format for API errors.
 * Provides consistent error structure across all endpoints.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

    /**
     * Error code (e.g., OUT_OF_STOCK, OPTIMISTIC_LOCK_EXCEPTION)
     */
    private String error;

    /**
     * Human-readable error message
     */
    private String message;

    /**
     * Suggested retry delay in milliseconds (optional)
     */
    private Integer retryAfter;

    /**
     * Error timestamp
     */
    private LocalDateTime timestamp;
}