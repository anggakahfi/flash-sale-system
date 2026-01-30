package com.thesis.flashsale.service;

import com.thesis.flashsale.dto.OrderRequest;
import com.thesis.flashsale.dto.OrderResponse;
import com.thesis.flashsale.entity.Order;
import com.thesis.flashsale.entity.Product;
import com.thesis.flashsale.exception.OutOfStockException;
import com.thesis.flashsale.repository.OrderRepository;
import com.thesis.flashsale.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation using NO concurrency control.
 * This is the baseline implementation to demonstrate race condition problems.
 * Expected behavior: Will allow overselling under high concurrency.
 */
@Service("noLockOrderService")
@RequiredArgsConstructor
@Slf4j
public class NoLockOrderService implements OrderService {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    /**
     * Create order without any concurrency control.
     * Race condition occurs between read and update operations.
     */
    @Override
    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        log.debug("Creating order with NO_LOCK strategy - productId: {}, userId: {}",
                request.getProductId(), request.getUserId());

        // STEP 1: Read current stock (no locking)
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found: " + request.getProductId()));

        // STEP 2: Check stock availability
        // RACE CONDITION: Multiple threads can pass this check simultaneously
        if (product.getStock() < request.getQuantity()) {
            log.warn("Insufficient stock for product {} - available: {}, requested: {}",
                    product.getId(), product.getStock(), request.getQuantity());
            throw new OutOfStockException(product.getId(), request.getQuantity(), product.getStock());
        }

        // STEP 3: Update stock
        // RACE CONDITION: If multiple threads reach here, stock can go negative
        product.setStock(product.getStock() - request.getQuantity());
        productRepository.save(product);

        // STEP 4: Create order record
        Order order = Order.builder()
                .productId(request.getProductId())
                .userId(request.getUserId())
                .quantity(request.getQuantity())
                .strategy("NO_LOCK")
                .status("SUCCESS")
                .build();

        Order savedOrder = orderRepository.save(order);

        log.info("Order created successfully - orderId: {}, strategy: NO_LOCK", savedOrder.getId());

        return OrderResponse.success(savedOrder.getId());
    }

    @Override
    public String getStrategyName() {
        return "NO_LOCK";
    }
}