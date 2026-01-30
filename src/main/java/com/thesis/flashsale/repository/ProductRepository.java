package com.thesis.flashsale.repository;

import com.thesis.flashsale.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for Product entity operations.
 * Spring Data JPA automatically implements this interface.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Find product by ID with optimistic locking.
     * The @Lock annotation ensures version is checked on update.
     *
     * @param id Product ID
     * @return Optional containing product if found
     */
    @Lock(LockModeType.OPTIMISTIC)
    Optional<Product> findById(Long id);

    /**
     * Update stock directly without fetching entity first.
     * Used by Redis strategy to sync stock to database.
     * This bypasses version checking to avoid conflicts.
     *
     * @param id Product ID
     * @param stock New stock value
     */
    @Modifying
    @Query("UPDATE Product p SET p.stock = :stock WHERE p.id = :id")
    void updateStockDirect(@Param("id") Long id, @Param("stock") Integer stock);

    /**
     * Get only stock value without fetching entire entity.
     * Useful for consistency checks and validation.
     *
     * @param id Product ID
     * @return Current stock value
     */
    @Query("SELECT p.stock FROM Product p WHERE p.id = :id")
    Integer getStockById(@Param("id") Long id);
}