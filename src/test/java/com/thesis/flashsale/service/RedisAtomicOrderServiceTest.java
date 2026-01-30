package com.thesis.flashsale.service;

import com.thesis.flashsale.dto.OrderRequest;
import com.thesis.flashsale.dto.OrderResponse;
import com.thesis.flashsale.entity.Order;
import com.thesis.flashsale.exception.OutOfStockException;
import com.thesis.flashsale.repository.OrderRepository;
import com.thesis.flashsale.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for RedisAtomicOrderService.
 * Tests Redis atomic operations and rollback behavior.
 */
@ExtendWith(MockitoExtension.class)
class RedisAtomicOrderServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private RedisAtomicOrderService service;

    private OrderRequest testRequest;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        testRequest = new OrderRequest(
                1L,
                "user_test",
                1,
                OrderRequest.Strategy.REDIS
        );
    }

    /**
     * Test successful order creation with Redis atomic decrement
     */
    @Test
    void createOrder_Success_WhenStockAvailable() {
        // Arrange
        when(valueOperations.decrement(anyString())).thenReturn(99L);

        Order savedOrder = Order.builder()
                .id(1L)
                .productId(1L)
                .userId("user_test")
                .quantity(1)
                .strategy("REDIS")
                .build();
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        // Act
        OrderResponse response = service.createOrder(testRequest);

        // Assert
        assertNotNull(response);
        assertEquals("SUCCESS", response.getStatus());
        assertEquals(1L, response.getOrderId());

        verify(valueOperations, times(1)).decrement("stock:product:1");
        verify(orderRepository, times(1)).save(any(Order.class));
    }

    /**
     * Test OutOfStockException thrown and rollback when stock goes negative
     */
    @Test
    void createOrder_ThrowsException_AndRollback_WhenStockNegative() {
        // Arrange - Redis decrement returns negative value
        when(valueOperations.decrement(anyString())).thenReturn(-1L);
        when(valueOperations.increment(anyString())).thenReturn(0L);

        // Act & Assert
        assertThrows(OutOfStockException.class, () -> service.createOrder(testRequest));

        // Verify rollback happened (increment called)
        verify(valueOperations, times(1)).decrement("stock:product:1");
        verify(valueOperations, times(1)).increment("stock:product:1");
        verify(orderRepository, never()).save(any(Order.class));
    }

    /**
     * Test handling of null return from Redis
     */
    @Test
    void createOrder_ThrowsException_WhenRedisReturnsNull() {
        // Arrange
        when(valueOperations.decrement(anyString())).thenReturn(null);
        when(valueOperations.increment(anyString())).thenReturn(0L);

        // Act & Assert
        assertThrows(OutOfStockException.class, () -> service.createOrder(testRequest));

        verify(valueOperations, times(1)).increment("stock:product:1");
    }

    /**
     * Test strategy name
     */
    @Test
    void getStrategyName_ReturnsCorrectName() {
        assertEquals("REDIS", service.getStrategyName());
    }
}