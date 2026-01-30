package com.thesis.flashsale.dto;

import com.thesis.flashsale.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for product information responses.
 * Separates persistence model from API contract.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductResponse {

    /**
     * Product ID
     */
    private Long id;

    /**
     * Product name
     */
    private String name;

    /**
     * Current stock quantity
     */
    private Integer stock;

    /**
     * Current version for optimistic locking
     */
    private Integer version;

    /**
     * Convert Product entity to ProductResponse DTO
     *
     * @param product Product entity
     * @return ProductResponse DTO
     */
    public static ProductResponse fromEntity(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .stock(product.getStock())
                .version(product.getVersion())
                .build();
    }
}