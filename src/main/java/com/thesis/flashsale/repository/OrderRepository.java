package com.thesis.flashsale.repository;

import com.thesis.flashsale.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Repository interface for Order entity operations.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Count total orders for a specific product.
     * Used for consistency validation after load tests.
     *
     * @param productId Product ID
     * @return Total number of orders
     */
    Long countByProductId(Long productId);

    /**
     * Find all orders by strategy for analysis.
     *
     * @param strategy Strategy name (NO_LOCK, OPTIMISTIC, REDIS)
     * @return List of orders using that strategy
     */
    List<Order> findByStrategy(String strategy);

    /**
     * Delete all orders for a specific product.
     * Used for cleanup between test runs.
     *
     * @param productId Product ID
     */
    @Modifying
    @Transactional
    void deleteByProductId(Long productId);

    /**
     * Get count of orders grouped by strategy.
     * Returns array of [strategy, count] pairs.
     *
     * @return List of Object arrays containing [strategy, count]
     */
    @Query("SELECT o.strategy, COUNT(o) FROM Order o GROUP BY o.strategy")
    List<Object[]> countByStrategy();

    /**
     * Count orders by product and strategy for detailed analysis.
     *
     * @param productId Product ID
     * @param strategy Strategy name
     * @return Count of orders
     */
    @Query("SELECT COUNT(o) FROM Order o WHERE o.productId = :productId AND o.strategy = :strategy")
    Long countByProductIdAndStrategy(@Param("productId") Long productId, @Param("strategy") String strategy);
}