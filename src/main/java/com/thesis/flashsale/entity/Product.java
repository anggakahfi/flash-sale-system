package com.thesis.flashsale.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Entity representing a product in the flash sale system.
 * Uses optimistic locking via @Version annotation to handle concurrent updates.
 */
@Entity
@Table(name = "products")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    /**
     * Primary key, auto-generated
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Product name
     */
    @Column(nullable = false)
    private String name;

    /**
     * Current stock quantity.
     * Database constraint ensures stock cannot be negative.
     */
    @Column(nullable = false)
    private Integer stock;

    /**
     * Version number for optimistic locking.
     * JPA automatically increments this on each update and checks it during save.
     * If version has changed since read, OptimisticLockException is thrown.
     */
    @Version
    @Column(nullable = false)
    private Integer version;

    /**
     * Timestamp when product was created
     */
    @Column(name = "created_at", updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    /**
     * Timestamp when product was last updated
     */
    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;
}