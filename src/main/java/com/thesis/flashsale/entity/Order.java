package com.thesis.flashsale.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Entity representing an order in the system.
 * Each order records which concurrency strategy was used for analysis purposes.
 */
@Entity
@Table(
        name = "orders",
        indexes = {
                @Index(name = "idx_product_id", columnList = "product_id"),
                @Index(name = "idx_created_at", columnList = "created_at"),
                @Index(name = "idx_strategy", columnList = "strategy"),
                @Index(name = "idx_user", columnList = "user_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    /**
     * Primary key, auto-generated
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Foreign key to products table
     */
    @Column(name = "product_id", nullable = false)
    private Long productId;

    /**
     * User identifier who placed the order
     */
    @Column(name = "user_id", nullable = false, length = 100)
    private String userId;

    /**
     * Quantity ordered
     */
    @Column(nullable = false)
    private Integer quantity;

    /**
     * Concurrency control strategy used: NO_LOCK, OPTIMISTIC, or REDIS
     */
    @Column(length = 20)
    private String strategy;

    /**
     * Order status: SUCCESS or FAILED
     */
    @Column(length = 20)
    @Builder.Default
    private String status = "SUCCESS";

    /**
     * Timestamp when order was created
     */
    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}