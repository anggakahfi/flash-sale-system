package com.thesis.flashsale.controller;

import com.thesis.flashsale.dto.OrderRequest;
import com.thesis.flashsale.dto.OrderResponse;
import com.thesis.flashsale.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for order operations.
 * Routes requests to appropriate service implementation based on strategy.
 */
@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Orders", description = "Order management endpoints")
@Slf4j
public class OrderController {

    private final Map<OrderRequest.Strategy, OrderService> serviceMap;

    /**
     * Constructor injection with strategy-to-service mapping
     */
    @Autowired
    public OrderController(
            @Qualifier("noLockOrderService") OrderService noLockService,
            @Qualifier("optimisticOrderService") OrderService optimisticService,
            @Qualifier("redisAtomicOrderService") OrderService redisService) {

        this.serviceMap = Map.of(
                OrderRequest.Strategy.NO_LOCK, noLockService,
                OrderRequest.Strategy.OPTIMISTIC, optimisticService,
                OrderRequest.Strategy.REDIS, redisService
        );
    }

    /**
     * Create a new order using specified concurrency strategy
     */
    @PostMapping
    @Operation(summary = "Create order",
            description = "Create a new order with specified concurrency control strategy")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Order created successfully"),
            @ApiResponse(responseCode = "409", description = "Out of stock or concurrent modification"),
            @ApiResponse(responseCode = "400", description = "Invalid request parameters")
    })
    public ResponseEntity<OrderResponse> createOrder(@RequestBody @Valid OrderRequest request) {
        log.info("Received order request - strategy: {}, productId: {}, userId: {}",
                request.getStrategy(), request.getProductId(), request.getUserId());

        // Route to appropriate service based on strategy
        OrderService service = serviceMap.get(request.getStrategy());
        if (service == null) {
            throw new IllegalArgumentException("Invalid strategy: " + request.getStrategy());
        }

        OrderResponse response = service.createOrder(request);

        log.info("Order created - orderId: {}, strategy: {}",
                response.getOrderId(), request.getStrategy());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}