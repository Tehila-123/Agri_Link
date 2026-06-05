package com.agrilink.order.controller;

import com.agrilink.order.dto.OrderRequest;
import com.agrilink.order.model.Order;
import com.agrilink.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Place orders, track status, and manage fulfillment")
public class OrderController {

    private final OrderService orderService;

    @Operation(
        summary = "Place a new order",
        description = """
            **BUYER only.** Calls product-service synchronously via Feign to:
            1. Verify the product exists and is active
            2. Check there is sufficient stock
            3. Reduce the stock atomically
            
            Then saves the order and publishes an async `order.placed` Kafka event.
            """,
        security = @SecurityRequirement(name = "Bearer")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Order placed successfully"),
        @ApiResponse(responseCode = "400", description = "Validation error, insufficient stock, or non-BUYER role"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token")
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        required = true,
        content = @Content(examples = @ExampleObject(value = """
            {
              "productId": "<paste-product-id-here>",
              "quantity": 10,
              "deliveryAddress": "456 Market Street, Mombasa, Kenya",
              "notes": "Please deliver before noon"
            }
            """))
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Order> create(
            @Valid @RequestBody OrderRequest request,
            @Parameter(hidden = true) @RequestHeader("X-User-Id")   String userId,
            @Parameter(hidden = true) @RequestHeader("X-User-Role") String role,
            @Parameter(hidden = true) @RequestHeader(value = "X-User-Name", defaultValue = "Buyer") String userName) {
        if (!"BUYER".equals(role))
            return Mono.error(new RuntimeException("Only buyers can place orders"));
        return orderService.createOrder(userId, userName, request);
    }

    @Operation(
        summary = "Get my orders (buyer view)",
        description = "Returns all orders placed by the logged-in buyer, newest first.",
        security = @SecurityRequirement(name = "Bearer")
    )
    @ApiResponse(responseCode = "200", description = "List of buyer's orders")
    @GetMapping("/buyer")
    public Flux<Order> getBuyerOrders(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") String userId) {
        return orderService.getBuyerOrders(userId);
    }

    @Operation(
        summary = "Get incoming orders (farmer view)",
        description = "Returns all orders received by the logged-in farmer, newest first.",
        security = @SecurityRequirement(name = "Bearer")
    )
    @ApiResponse(responseCode = "200", description = "List of farmer's orders")
    @GetMapping("/farmer")
    public Flux<Order> getFarmerOrders(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") String userId) {
        return orderService.getFarmerOrders(userId);
    }

    @Operation(
        summary = "Update order status",
        description = """
            **FARMER only.** Advance the order through its lifecycle.
            
            Valid transitions:
            - `PENDING` → `CONFIRMED` or `CANCELLED`
            - `CONFIRMED` → `SHIPPED` or `CANCELLED`
            - `SHIPPED` → `DELIVERED`
            
            Publishes an async `order.status.changed` Kafka event after saving.
            """,
        security = @SecurityRequirement(name = "Bearer")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Status updated"),
        @ApiResponse(responseCode = "403", description = "Not the farmer who owns this order"),
        @ApiResponse(responseCode = "404", description = "Order not found")
    })
    @PutMapping("/{id}/status")
    public Mono<Order> updateStatus(
            @Parameter(description = "Order ID") @PathVariable String id,
            @Parameter(description = "New status: CONFIRMED, SHIPPED, DELIVERED, or CANCELLED")
            @RequestParam Order.OrderStatus status,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") String userId) {
        return orderService.updateStatus(id, userId, status);
    }
}
