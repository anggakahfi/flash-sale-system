package com.thesis.flashsale.exception;

/**
 * Exception thrown when product stock is insufficient for the requested quantity.
 * This is a business logic exception, not a system error.
 */
public class OutOfStockException extends RuntimeException {

    private final Long productId;
    private final Integer requestedQuantity;
    private final Integer availableStock;

    /**
     * Constructor with simple message
     *
     * @param message Error message
     */
    public class OutOfStockException(String message) {
        super(message);
        this.productId = null;
        this.requestedQuantity = null;
        this.availableStock = null;
    }

    /**
     * Constructor with detailed information
     *
     * @param productId Product ID
     * @param requested Requested quantity
     * @param available Available stock
     */
    public OutOfStockException(Long productId, Integer requested, Integer available) {
        super(String.format("Product %d out of stock: requested=%d, available=%d",
                productId, requested, available));
        this.productId = productId;
        this.requestedQuantity = requested;
        this.availableStock = available;
    }

    public Long getProductId() {
        return productId;
    }

    public Integer getRequestedQuantity() {
        return requestedQuantity;
    }

    public Integer getAvailableStock() {
        return availableStock;
    }
}