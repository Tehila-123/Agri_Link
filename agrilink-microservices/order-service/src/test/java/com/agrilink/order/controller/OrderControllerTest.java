package com.agrilink.order.controller;

import com.agrilink.order.config.TestSecurityConfig;
import com.agrilink.order.model.Order;
import com.agrilink.order.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@WebFluxTest(OrderController.class)
@Import(TestSecurityConfig.class)
class OrderControllerTest {

    @Autowired WebTestClient webClient;
    @MockBean  OrderService  orderService;

    private final Order sampleOrder = Order.builder()
            .id("order-1")
            .buyerId("buyer-1")
            .buyerName("Bob Buyer")
            .farmerId("farmer-1")
            .productId("prod-1")
            .productName("Organic Tomatoes")
            .quantity(10)
            .totalAmount(new BigDecimal("25.00"))
            .status(Order.OrderStatus.PENDING)
            .build();

    @Test
    @DisplayName("POST /api/orders — BUYER creates order, returns 201")
    void createOrder_returns201() {
        when(orderService.createOrder(eq("buyer-1"), anyString(), any()))
                .thenReturn(Mono.just(sampleOrder));

        webClient.post().uri("/api/orders")
                .header("X-User-Id",   "buyer-1")
                .header("X-User-Role", "BUYER")
                .header("X-User-Name", "Bob Buyer")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "productId": "prod-1",
                          "quantity": 10,
                          "deliveryAddress": "123 Main St"
                        }
                        """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo("order-1")
                .jsonPath("$.status").isEqualTo("PENDING")
                .jsonPath("$.totalAmount").isEqualTo(25.0);
    }

    @Test
    @DisplayName("POST /api/orders — FARMER role gets 400 error")
    void createOrder_farmerRole_returns400() {
        webClient.post().uri("/api/orders")
                .header("X-User-Id",   "farmer-1")
                .header("X-User-Role", "FARMER")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        { "productId": "prod-1", "quantity": 10, "deliveryAddress": "123 St" }
                        """)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("GET /api/orders/buyer — returns buyer's order list")
    void getBuyerOrders_returns200() {
        when(orderService.getBuyerOrders("buyer-1")).thenReturn(Flux.just(sampleOrder));

        webClient.get().uri("/api/orders/buyer")
                .header("X-User-Id", "buyer-1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].id").isEqualTo("order-1")
                .jsonPath("$[0].status").isEqualTo("PENDING");
    }

    @Test
    @DisplayName("GET /api/orders/farmer — returns farmer's order list")
    void getFarmerOrders_returns200() {
        when(orderService.getFarmerOrders("farmer-1")).thenReturn(Flux.just(sampleOrder));

        webClient.get().uri("/api/orders/farmer")
                .header("X-User-Id", "farmer-1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].farmerId").isEqualTo("farmer-1");
    }

    @Test
    @DisplayName("PUT /api/orders/{id}/status — farmer advances status")
    void updateStatus_returns200() {
        Order confirmed = Order.builder()
                .id("order-1").status(Order.OrderStatus.CONFIRMED).build();

        when(orderService.updateStatus("order-1", "farmer-1", Order.OrderStatus.CONFIRMED))
                .thenReturn(Mono.just(confirmed));

        webClient.put().uri("/api/orders/order-1/status?status=CONFIRMED")
                .header("X-User-Id", "farmer-1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("POST /api/orders — missing required field returns 400")
    void createOrder_missingField_returns400() {
        webClient.post().uri("/api/orders")
                .header("X-User-Id",   "buyer-1")
                .header("X-User-Role", "BUYER")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        { "quantity": 10 }
                        """)
                .exchange()
                .expectStatus().isBadRequest();
    }
}
