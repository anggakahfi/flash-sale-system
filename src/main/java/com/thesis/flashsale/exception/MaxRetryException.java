package com.thesis.flashsale.exception;

/**
 * Exception thrown when maximum retry attempts are exceeded.
 * Occurs in optimistic locking when conflicts cannot be resolved after retries.
 */
public class MaxRetryException extends RuntimeException {

    private final int maxAttempts;

    /**
     * Constructor with retry information
     *
     * @param message Error message
     * @param maxAttempts Maximum attempts that were tried
     */
    public MaxRetryException(String message, int maxAttempts) {
        super(message);
        this.maxAttempts = maxAttempts;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }
}