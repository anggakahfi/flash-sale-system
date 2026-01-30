package com.thesis.flashsale.controller;

import com.thesis.flashsale.dto.ResetRequest;
import com.thesis.flashsale.entity.Product;
import com.thesis.flashsale.repository.OrderRepository;
import com.thesis.flashsale.repository.ProductRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for admin/testing operations.
 * Provides endpoints for resetting state between test runs.
 */
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "Administrative endpoints for testing")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final RedisTemplate<String, String> redisTemplate;

    private static final String STOCK_KEY_PREFIX = "stock:product:";

    /**
     * Reset product stock and clear orders
     * Used to reset state between load test runs
     */
    @PostMapping("/reset")
    @Operation(summary = "Reset stock",
            description = "Reset product stock and clear all orders for clean test runs")
    public ResponseEntity<Map<String, Object>> resetStock(@RequestBody @Valid ResetRequest request) {
        log.info("Resetting stock - productId: {}, stock: {}",
                request.getProductId(), request.getStock());

        // Reset PostgreSQL
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found: " + request.getProductId()));

        product.setStock(request.getStock());
        product.setVersion(0);
        productRepository.save(product);

        // Reset Redis
        String redisKey = STOCK_KEY_PREFIX + request.getProductId();
        redisTemplate.opsForValue().set(redisKey, String.valueOf(request.getStock()));

        // Clear old orders
        long deletedOrders = orderRepository.countByProductId(request.getProductId());
        orderRepository.deleteByProductId(request.getProductId());

        log.info("Reset complete - productId: {}, stock: {}, deleted orders: {}",
                request.getProductId(), request.getStock(), deletedOrders);

        Map<String, Object> response = new HashMap<>();
        response.put("productId", request.getProductId());
        response.put("newStock", request.getStock());
        response.put("deletedOrders", deletedOrders);
        response.put("message", "Stock reset successful");

        return ResponseEntity.ok(response);
    }

    /**
     * Get current system metrics for debugging
     */
    @GetMapping("/metrics")
    @Operation(summary = "Get metrics", description = "Retrieve current system metrics")
    public ResponseEntity<Map<String, Object>> getMetrics() {
        Map<String, Object> metrics = new HashMap<>();

        // Count orders by strategy
        var strategyCounts = orderRepository.countByStrategy();
        Map<String, Long> strategyMap = new HashMap<>();
        for (Object[] row : strategyCounts) {
            strategyMap.put((String) row[0], (Long) row[1]);
        }

        metrics.put("ordersByStrategy", strategyMap);
        metrics.put("totalOrders", orderRepository.count());
        metrics.put("totalProducts", productRepository.count());

        return ResponseEntity.ok(metrics);
    }
}