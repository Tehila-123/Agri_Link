package com.agrilink.controller;

import com.agrilink.dto.OrderRequest;
import com.agrilink.model.Order;
import com.agrilink.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Order> createOrder(@Valid @RequestBody OrderRequest request, Authentication auth) {
        return orderService.createOrder(auth.getName(), request);
    }

    @GetMapping("/buyer")
    public Flux<Order> getBuyerOrders(Authentication auth) {
        return orderService.getBuyerOrders(auth.getName());
    }

    @GetMapping("/farmer")
    public Flux<Order> getFarmerOrders(Authentication auth) {
        return orderService.getFarmerOrders(auth.getName());
    }

    @PutMapping("/{id}/status")
    public Mono<Order> updateStatus(@PathVariable String id,
                                     @RequestParam Order.OrderStatus status,
                                     Authentication auth) {
        return orderService.updateOrderStatus(id, auth.getName(), status);
    }
}
