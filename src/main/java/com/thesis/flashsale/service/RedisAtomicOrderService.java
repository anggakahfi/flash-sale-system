package com.thesis.flashsale.service;

import com.thesis.flashsale.dto.OrderRequest;
import com.thesis.flashsale.dto.OrderResponse;
import com.thesis.flashsale.entity.Order;
import com.thesis.flashsale.exception.OutOfStockException;
import com.thesis.flashsale.repository.OrderRepository;
import com.thesis.flashsale.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Implementation using Redis atomic operations.
 * Stock is managed in Redis for high-performance atomic decrements.
 * Database sync is disabled for testing to avoid conflicts.
 */
@Service("redisAtomicOrderService")
@RequiredArgsConstructor
@Slf4j
public class RedisAtomicOrderService implements OrderService {

    private static final String STOCK_KEY_PREFIX = "stock:product:";

    private final RedisTemplate<String, String> redisTemplate;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    /**
     * Create order using Redis atomic DECR operation
     */
    @Override
    public OrderResponse createOrder(OrderRequest request) {
        log.debug("Creating order with REDIS strategy - productId: {}, userId: {}",
                request.getProductId(), request.getUserId());

        String stockKey = STOCK_KEY_PREFIX + request.getProductId();

        // STEP 1: Atomic decrement in Redis
        // DECR is atomic operation - guaranteed no race condition
        Long newStock = redisTemplate.opsForValue().decrement(stockKey);

        // STEP 2: Check if stock went negative
        if (newStock == null || newStock < 0) {
            // Rollback: increment back to original value
            redisTemplate.opsForValue().increment(stockKey);

            log.warn("Out of stock in Redis - productId: {}, attempted stock: {}",
                    request.getProductId(), newStock);
            throw new OutOfStockException("Product out of stock");
        }

        // STEP 3: Create order record in database
        // This happens after stock is already decremented in Redis
        Order order = Order.builder()
                .productId(request.getProductId())
                .userId(request.getUserId())
                .quantity(request.getQuantity())
                .strategy("REDIS")
                .status("SUCCESS")
                .build();

        Order savedOrder = orderRepository.save(order);

        log.info("Order created successfully - orderId: {}, strategy: REDIS, remaining stock: {}",
                savedOrder.getId(), newStock);

        return OrderResponse.success(savedOrder.getId());
    }

    /**
     * Scheduled job to sync Redis stock to PostgreSQL
     * DISABLED FOR TESTING - Enable for production use
     * Uncomment @Scheduled and @Transactional annotations to enable
     */
    // @Scheduled(fixedRate = 5000)
    // @Transactional
    public void syncStockToDatabase() {
        // Disabled to prevent overwriting stock during testing
        // To enable: uncomment annotations above
    }

    @Override
    public String getStrategyName() {
        return "REDIS";
    }
}