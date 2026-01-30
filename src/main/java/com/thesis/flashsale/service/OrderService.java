package com.thesis.flashsale.service;

import com.thesis.flashsale.dto.OrderRequest;
import com.thesis.flashsale.dto.OrderResponse;

/**
 * Interface defining contract for order service implementations.
 * Each implementation uses a different concurrency control strategy.
 */
public interface OrderService {

    /**
     * Create an order using the specific concurrency control strategy
     *
     * @param request Order request containing product ID, user ID, and quantity
     * @return OrderResponse with order details or error information
     * @throws OutOfStockException when product stock is insufficient
     * @throws OptimisticLockException when concurrent modification is detected
     */
    OrderResponse createOrder(OrderRequest request);

    /**
     * Get the strategy name for this implementation
     *
     * @return Strategy name (NO_LOCK, OPTIMISTIC, or REDIS)
     */
    String getStrategyName();
}