package com.thesis.flashsale.controller;

import com.thesis.flashsale.dto.ProductResponse;
import com.thesis.flashsale.entity.Product;
import com.thesis.flashsale.repository.ProductRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for product operations.
 * Provides read-only access to product information.
 */
@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product information endpoints")
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ProductRepository productRepository;

    /**
     * Get product by ID
     */
    @GetMapping("/{id}")
    @Operation(summary = "Get product", description = "Retrieve product information by ID")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable Long id) {
        log.debug("Fetching product with id: {}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));

        ProductResponse response = ProductResponse.fromEntity(product);
        return ResponseEntity.ok(response);
    }
}