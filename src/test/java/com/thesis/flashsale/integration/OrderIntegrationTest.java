package com.thesis.flashsale.integration;

import com.thesis.flashsale.dto.OrderRequest;
import com.thesis.flashsale.dto.OrderResponse;
import com.thesis.flashsale.entity.Product;
import com.thesis.flashsale.repository.OrderRepository;
import com.thesis.flashsale.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for order creation flow.
 * Tests full stack from HTTP request to database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class OrderIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        // Clean up database
        orderRepository.deleteAll();
        productRepository.deleteAll();

        // Insert test product
        Product product = Product.builder()
                .name("Test Product")
                .stock(100)
                .version(0)
                .build();
        productRepository.save(product);
    }

    /**
     * Test single order creation succeeds
     */
    @Test
    void createOrder_Success_WithOptimisticStrategy() {
        // Arrange
        OrderRequest request = new OrderRequest(
                1L,
                "user_test",
                1,
                OrderRequest.Strategy.OPTIMISTIC
        );

        // Act
        ResponseEntity<OrderResponse> response = restTemplate.postForEntity(
                "/api/v1/orders",
                request,
                OrderResponse.class
        );

        // Assert
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("SUCCESS", response.getBody().getStatus());

        // Verify database state
        Product product = productRepository.findById(1L).orElseThrow();
        assertEquals(99, product.getStock());

        long orderCount = orderRepository.countByProductId(1L);
        assertEquals(1, orderCount);
    }

    /**
     * Test concurrent orders with optimistic locking prevents overselling
     */
    @Test
    void concurrentOrders_PreventOverselling_WithOptimisticStrategy() throws InterruptedException {
        // Arrange
        int threadCount = 10;
        int ordersPerThread = 15;
        int totalAttempts = threadCount * ordersPerThread;
        int initialStock = 100;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        // Act - Submit concurrent requests
        for (int i = 0; i < threadCount; i++) {
            final String userId = "user_" + i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < ordersPerThread; j++) {
                        OrderRequest request = new OrderRequest(
                                1L,
                                userId,
                                1,
                                OrderRequest.Strategy.OPTIMISTIC
                        );

                        ResponseEntity<OrderResponse> response = restTemplate.postForEntity(
                                "/api/v1/orders",
                                request,
                                OrderResponse.class
                        );

                        if (response.getStatusCode() == HttpStatus.CREATED) {
                            successCount.incrementAndGet();
                        } else {
                            failureCount.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        // Assert - Verify consistency
        Product product = productRepository.findById(1L).orElseThrow();
        Long totalOrders = orderRepository.countByProductId(1L);

        // Total orders should equal stock consumed
        assertEquals(totalOrders, initialStock - product.getStock());

        // Final stock should be 0 (all sold) or positive (some sold)
        assertTrue(product.getStock() >= 0, "Stock should not be negative");

        // Total successful orders should not exceed initial stock
        assertTrue(totalOrders <= initialStock, "Orders should not exceed initial stock");

        System.out.println("Total attempts: " + totalAttempts);
        System.out.println("Successful orders: " + successCount.get());
        System.out.println("Failed orders: " + failureCount.get());
        System.out.println("Final stock: " + product.getStock());
        System.out.println("Orders in DB: " + totalOrders);
    }

    /**
     * Test out of stock returns 409 Conflict
     */
    @Test
    void createOrder_Returns409_WhenOutOfStock() {
        // Arrange - Set stock to 0
        Product product = productRepository.findById(1L).orElseThrow();
        product.setStock(0);
        productRepository.save(product);

        OrderRequest request = new OrderRequest(
                1L,
                "user_test",
                1,
                OrderRequest.Strategy.OPTIMISTIC
        );

        // Act
        ResponseEntity<OrderResponse> response = restTemplate.postForEntity(
                "/api/v1/orders",
                request,
                OrderResponse.class
        );

        // Assert
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }
}