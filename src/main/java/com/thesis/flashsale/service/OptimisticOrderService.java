package com.thesis.flashsale.service;

import com.thesis.flashsale.dto.OrderRequest;
import com.thesis.flashsale.dto.OrderResponse;
import com.thesis.flashsale.entity.Order;
import com.thesis.flashsale.entity.Product;
import com.thesis.flashsale.exception.MaxRetryException;
import com.thesis.flashsale.exception.OutOfStockException;
import com.thesis.flashsale.repository.OrderRepository;
import com.thesis.flashsale.repository.ProductRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.OptimisticLockException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation using optimistic locking with automatic retry.
 * Uses JPA @Version annotation to detect concurrent modifications.
 * Retries failed transactions with exponential backoff.
 */
@Service("optimisticOrderService")
@Slf4j
public class OptimisticOrderService implements OrderService {

    private static final int MAX_RETRIES = 3;
    private static final long INITIAL_BACKOFF_MS = 50;

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final Counter retryCounter;
    private final Counter maxRetryCounter;

    @Autowired
    public OptimisticOrderService(
            ProductRepository productRepository,
            OrderRepository orderRepository,
            MeterRegistry meterRegistry) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;

        // Initialize metrics counters
        this.retryCounter = meterRegistry.counter("optimistic.retry.attempts");
        this.maxRetryCounter = meterRegistry.counter("optimistic.retry.max_exceeded");
    }

    /**
     * Create order with optimistic locking and retry mechanism
     */
    @Override
    public OrderResponse createOrder(OrderRequest request) {
        int attempt = 0;

        while (attempt < MAX_RETRIES) {
            try {
                return createOrderWithOptimisticLock(request);
            } catch (OptimisticLockException e) {
                attempt++;
                retryCounter.increment();

                if (attempt >= MAX_RETRIES) {
                    maxRetryCounter.increment();
                    log.error("Max retries exceeded for order - userId: {}, attempts: {}",
                            request.getUserId(), attempt);
                    throw new MaxRetryException(
                            "Failed to create order after " + MAX_RETRIES + " attempts",
                            MAX_RETRIES);
                }

                // Exponential backoff: 50ms, 100ms, 200ms
                long backoffMs = INITIAL_BACKOFF_MS * (1L << attempt);
                log.warn("Retry attempt {} for userId: {} after {}ms",
                        attempt, request.getUserId(), backoffMs);

                try {
                    Thread.sleep(backoffMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Retry interrupted", ie);
                }
            }
        }

        // Should never reach here
        throw new IllegalStateException("Unexpected state in retry loop");
    }

    /**
     * Internal method that performs the actual order creation with optimistic locking
     */
    @Transactional
    private OrderResponse createOrderWithOptimisticLock(OrderRequest request) {
        log.debug("Creating order with OPTIMISTIC strategy - productId: {}, userId: {}",
                request.getProductId(), request.getUserId());

        // STEP 1: Read product with version number
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found: " + request.getProductId()));

        // STEP 2: Check stock availability
        if (product.getStock() < request.getQuantity()) {
            log.warn("Insufficient stock for product {} - available: {}, requested: {}",
                    product.getId(), product.getStock(), request.getQuantity());
            throw new OutOfStockException(product.getId(), request.getQuantity(), product.getStock());
        }

        // STEP 3: Update stock
        // JPA will automatically check if version has changed since read
        // If changed, OptimisticLockException is thrown
        product.setStock(product.getStock() - request.getQuantity());
        productRepository.save(product);

        // STEP 4: Create order record
        Order order = Order.builder()
                .productId(request.getProductId())
                .userId(request.getUserId())
                .quantity(request.getQuantity())
                .strategy("OPTIMISTIC")
                .status("SUCCESS")
                .build();

        Order savedOrder = orderRepository.save(order);

        log.info("Order created successfully - orderId: {}, strategy: OPTIMISTIC", savedOrder.getId());

        return OrderResponse.success(savedOrder.getId());
    }

    @Override
    public String getStrategyName() {
        return "OPTIMISTIC";
    }
}