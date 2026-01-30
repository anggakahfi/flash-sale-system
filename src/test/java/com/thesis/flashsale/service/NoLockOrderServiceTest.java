package com.thesis.flashsale.service;

import com.thesis.flashsale.dto.OrderRequest;
import com.thesis.flashsale.dto.OrderResponse;
import com.thesis.flashsale.entity.Order;
import com.thesis.flashsale.entity.Product;
import com.thesis.flashsale.exception.OutOfStockException;
import com.thesis.flashsale.repository.OrderRepository;
import com.thesis.flashsale.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for NoLockOrderService.
 * Uses Mockito to mock repository dependencies.
 */
@ExtendWith(MockitoExtension.class)
class NoLockOrderServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private NoLockOrderService service;

    private Product testProduct;
    private OrderRequest testRequest;

    @BeforeEach
    void setUp() {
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
                OrderRequest.Strategy.NO_LOCK
        );
    }

    /**
     * Test successful order creation when stock is sufficient
     */
    @Test
    void createOrder_Success_WhenStockSufficient() {
        // Arrange
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));
        when(productRepository.save(any(Product.class))).thenReturn(testProduct);

        Order savedOrder = Order.builder()
                .id(1L)
                .productId(1L)
                .userId("user_test")
                .quantity(1)
                .strategy("NO_LOCK")
                .build();
        when(orderRepository.save(any(Order.class))).thenReturn(savedOrder);

        // Act
        OrderResponse response = service.createOrder(testRequest);

        // Assert
        assertNotNull(response);
        assertEquals("SUCCESS", response.getStatus());
        assertEquals(1L, response.getOrderId());

        // Verify repository interactions
        verify(productRepository, times(1)).findById(1L);
        verify(productRepository, times(1)).save(any(Product.class));
        verify(orderRepository, times(1)).save(any(Order.class));

        // Verify stock was decremented
        assertEquals(99, testProduct.getStock());
    }

    /**
     * Test that OutOfStockException is thrown when stock is insufficient
     */
    @Test
    void createOrder_ThrowsException_WhenOutOfStock() {
        // Arrange
        testProduct.setStock(0);
        when(productRepository.findById(1L)).thenReturn(Optional.of(testProduct));

        // Act & Assert
        assertThrows(OutOfStockException.class, () -> service.createOrder(testRequest));

        // Verify that save was never called
        verify(productRepository, never()).save(any(Product.class));
        verify(orderRepository, never()).save(any(Order.class));
    }

    /**
     * Test that exception is thrown when product not found
     */
    @Test
    void createOrder_ThrowsException_WhenProductNotFound() {
        // Arrange
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(RuntimeException.class, () -> service.createOrder(testRequest));
    }

    /**
     * Test strategy name
     */
    @Test
    void getStrategyName_ReturnsCorrectName() {
        assertEquals("NO_LOCK", service.getStrategyName());
    }
}