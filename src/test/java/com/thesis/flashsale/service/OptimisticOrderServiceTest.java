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
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for OptimisticOrderService.
 * Tests retry mechanism and optimistic locking behavior.
 */
@ExtendWith(MockitoExtension.class)
class OptimisticOrderServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    private MeterRegistry meterRegistry;
    private OptimisticOrderService service;

    private Product testProduct;
    private OrderRequest testRequest;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        service = new OptimisticOrderService(productRepository, orderRepository, meterRegistry);

        testProduct = Product.builder()
                .id(1L)
                .name("Test Product")
                .stock(100)
                .version(0)
                .build();

        testRequest = new OrderRequest(
                1L,
                "user_test",
                1,
                OrderRequest.Strategy.OPTIMISTIC
        );
    }

    /**
     * Test successful order creation on first attempt
     */
    @Test
    void createOrder_Success_OnFirstAttempt() {
        // Arrange
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        Order savedOrder = Order.builder()
                .id(1L)
                .productId(1L)
                .userId("user_test")
                .quantity(1)
                .strategy("OPTIMISTIC")
                .build();
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        // Act
        OrderResponse response = service.createOrder(testRequest);

        // Assert
        assertNotNull(response);
        assertEquals("SUCCESS", response.getStatus());
        assertEquals(1L, response.getOrderId());

        verify(productRepository, times(1)).findById(1L);
        verify(productRepository, times(1)).save(any(Product.class));
    }

    /**
     * Test retry mechanism when OptimisticLockException occurs
     */
    @Test
    void createOrder_Success_AfterRetry() {
        // Arrange
        Product firstReadProduct = Product.builder()
                .id(1L)
                .name("Test Product")
                .stock(100)
                .version(0)
                .build();

        Product secondReadProduct = Product.builder()
                .id(1L)
                .name("Test Product")
                .stock(99)
                .version(1)
                .build();

        when(productRepository.findById(1L))
                .thenReturn(Optional.of(firstReadProduct))
                .thenReturn(Optional.of(secondReadProduct));

        // First save throws OptimisticLockException, second succeeds
        when(productRepository.save(any(Product.class)))
                .thenThrow(new OptimisticLockException("Version mismatch"))
                .thenReturn(secondReadProduct);

        Order savedOrder = Order.builder()
                .id(1L)
                .productId(1L)
                .userId("user_test")
                .quantity(1)
                .strategy("OPTIMISTIC")
                .build();
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        // Act
        OrderResponse response = service.createOrder(testRequest);

        // Assert
        assertNotNull(response);
        assertEquals("SUCCESS", response.getStatus());

        // Verify retry happened
        verify(productRepository, times(2)).findById(1L);
        verify(productRepository, times(2)).save(any(Product.class));

        // Check retry counter incremented
        Counter retryCounter = meterRegistry.find("optimistic.retry.attempts").counter();
        assertNotNull(retryCounter);
        assertEquals(1.0, retryCounter.count());
    }

    /**
     * Test MaxRetryException thrown after max retries exceeded
     */
    @Test
    void createOrder_ThrowsMaxRetryException_WhenRetriesExceeded() {
        // Arrange
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class)))
                .thenThrow(new OptimisticLockException("Version mismatch"));

        // Act & Assert
        assertThrows(MaxRetryException.class, () -> service.createOrder(testRequest));

        // Verify max retries attempted
        verify(productRepository, times(3)).findById(1L);
        verify(productRepository, times(3)).save(any(Product.class));

        // Check max retry counter incremented
        Counter maxRetryCounter = meterRegistry.find("optimistic.retry.max_exceeded").counter();
        assertNotNull(maxRetryCounter);
        assertEquals(1.0, maxRetryCounter.count());
    }

    /**
     * Test OutOfStockException thrown when stock insufficient
     */
    @Test
    void createOrder_ThrowsOutOfStock_WhenStockInsufficient() {
        // Arrange
        testProduct.setStock(0);
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));

        // Act & Assert
        assertThrows(OutOfStockException.class, () -> service.createOrder(testRequest));

        verify(productRepository, never()).save(any(Product.class));
    }

    /**
     * Test strategy name
     */
    @Test
    void getStrategyName_ReturnsCorrectName() {
        assertEquals("OPTIMISTIC", service.getStrategyName());
    }
}