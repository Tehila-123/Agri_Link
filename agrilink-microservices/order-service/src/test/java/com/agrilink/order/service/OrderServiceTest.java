package com.agrilink.order.service;

import com.agrilink.order.client.ProductClient;
import com.agrilink.order.dto.OrderRequest;
import com.agrilink.order.dto.ProductResponse;
import com.agrilink.order.event.OrderEventPublisher;
import com.agrilink.order.model.Order;
import com.agrilink.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for OrderService.
 *
 * Key tests:
 * - Feign (ProductClient) is mocked — verifies synchronous call behaviour
 * - Kafka (OrderEventPublisher) is mocked — verifies async event is published
 * - Stock-check logic is tested (insufficient stock, inactive product, etc.)
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository    orderRepository;
    @Mock private ProductClient      productClient;    // Feign — synchronous mock
    @Mock private OrderEventPublisher eventPublisher;  // Kafka  — async mock

    @InjectMocks private OrderService orderService;

    private ProductResponse activeProduct;
    private OrderRequest    orderRequest;

    @BeforeEach
    void setUp() {
        activeProduct = new ProductResponse();
        activeProduct.setId("prod-1");
        activeProduct.setFarmerId("farmer-1");
        activeProduct.setFarmerName("Jane Farmer");
        activeProduct.setName("Organic Tomatoes");
        activeProduct.setPrice(new BigDecimal("2.50"));
        activeProduct.setQuantity(100);
        activeProduct.setActive(true);

        orderRequest = new OrderRequest();
        orderRequest.setProductId("prod-1");
        orderRequest.setQuantity(10);
        orderRequest.setDeliveryAddress("123 Main St, Nairobi");
    }

    // ── CREATE ORDER ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("createOrder: success — Feign called, stock reduced, order saved, Kafka fired")
    void createOrder_success() {
        // Stub Feign (synchronous call to product-service)
        when(productClient.getProduct("prod-1")).thenReturn(activeProduct);
        when(productClient.reduceStock("prod-1", 10)).thenReturn(activeProduct);

        Order savedOrder = Order.builder()
                .id("order-1")
                .buyerId("buyer-1")
                .buyerName("Bob Buyer")
                .farmerId("farmer-1")
                .farmerName("Jane Farmer")
                .productId("prod-1")
                .productName("Organic Tomatoes")
                .quantity(10)
                .totalAmount(new BigDecimal("25.00"))
                .status(Order.OrderStatus.PENDING)
                .deliveryAddress("123 Main St, Nairobi")
                .build();

        when(orderRepository.save(any(Order.class))).thenReturn(Mono.just(savedOrder));
        doNothing().when(eventPublisher).publishOrderPlaced(any(Order.class));

        StepVerifier.create(orderService.createOrder("buyer-1", "Bob Buyer", orderRequest))
                .assertNext(order -> {
                    assertThat(order.getId()).isEqualTo("order-1");
                    assertThat(order.getBuyerId()).isEqualTo("buyer-1");
                    assertThat(order.getFarmerId()).isEqualTo("farmer-1");
                    assertThat(order.getQuantity()).isEqualTo(10);
                    assertThat(order.getTotalAmount()).isEqualByComparingTo("25.00");
                    assertThat(order.getStatus()).isEqualTo(Order.OrderStatus.PENDING);
                })
                .verifyComplete();

        // Verify synchronous Feign calls happened
        verify(productClient).getProduct("prod-1");
        verify(productClient).reduceStock("prod-1", 10);

        // Verify async Kafka event was published after save
        verify(eventPublisher).publishOrderPlaced(savedOrder);

        // Verify order was persisted
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    @DisplayName("createOrder: product not found (Feign returns null) returns error")
    void createOrder_productNotFound() {
        when(productClient.getProduct("prod-1")).thenReturn(null);

        StepVerifier.create(orderService.createOrder("buyer-1", "Bob", orderRequest))
                .expectErrorMatches(ex ->
                        ex instanceof RuntimeException &&
                        ex.getMessage().contains("Product not found"))
                .verify();

        // No stock reduction, no save, no Kafka event
        verify(productClient, never()).reduceStock(anyString(), anyInt());
        verify(orderRepository, never()).save(any());
        verify(eventPublisher, never()).publishOrderPlaced(any());
    }

    @Test
    @DisplayName("createOrder: inactive product returns error")
    void createOrder_inactiveProduct() {
        activeProduct.setActive(false);
        when(productClient.getProduct("prod-1")).thenReturn(activeProduct);

        StepVerifier.create(orderService.createOrder("buyer-1", "Bob", orderRequest))
                .expectErrorMatches(ex ->
                        ex instanceof RuntimeException &&
                        ex.getMessage().contains("inactive"))
                .verify();

        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("createOrder: insufficient stock returns error with available qty")
    void createOrder_insufficientStock() {
        activeProduct.setQuantity(5);   // only 5 available, buyer wants 10
        when(productClient.getProduct("prod-1")).thenReturn(activeProduct);

        StepVerifier.create(orderService.createOrder("buyer-1", "Bob", orderRequest))
                .expectErrorMatches(ex ->
                        ex instanceof RuntimeException &&
                        ex.getMessage().contains("Insufficient stock") &&
                        ex.getMessage().contains("5"))
                .verify();

        verify(productClient, never()).reduceStock(anyString(), anyInt());
        verify(orderRepository, never()).save(any());
    }

    @Test
    @DisplayName("createOrder: Feign reduceStock fails (returns null) returns error")
    void createOrder_reduceStockFails() {
        when(productClient.getProduct("prod-1")).thenReturn(activeProduct);
        when(productClient.reduceStock("prod-1", 10)).thenReturn(null); // fallback returns null

        StepVerifier.create(orderService.createOrder("buyer-1", "Bob", orderRequest))
                .expectErrorMatches(ex ->
                        ex instanceof RuntimeException &&
                        ex.getMessage().contains("product-service unavailable"))
                .verify();

        verify(orderRepository, never()).save(any());
        verify(eventPublisher, never()).publishOrderPlaced(any());
    }

    // ── GET ORDERS ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getBuyerOrders: returns Flux of buyer's orders newest first")
    void getBuyerOrders_returnsList() {
        Order o1 = Order.builder().id("o1").buyerId("buyer-1").build();
        Order o2 = Order.builder().id("o2").buyerId("buyer-1").build();

        when(orderRepository.findByBuyerIdOrderByCreatedAtDesc("buyer-1"))
                .thenReturn(Flux.just(o1, o2));

        StepVerifier.create(orderService.getBuyerOrders("buyer-1"))
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    @DisplayName("getBuyerOrders: no orders returns empty Flux")
    void getBuyerOrders_empty() {
        when(orderRepository.findByBuyerIdOrderByCreatedAtDesc("buyer-1"))
                .thenReturn(Flux.empty());

        StepVerifier.create(orderService.getBuyerOrders("buyer-1"))
                .verifyComplete();
    }

    // ── UPDATE STATUS ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("updateStatus: farmer can advance order to CONFIRMED")
    void updateStatus_success() {
        Order pendingOrder = Order.builder()
                .id("order-1")
                .farmerId("farmer-1")
                .buyerId("buyer-1")
                .productName("Tomatoes")
                .status(Order.OrderStatus.PENDING)
                .build();

        Order confirmedOrder = Order.builder()
                .id("order-1")
                .farmerId("farmer-1")
                .buyerId("buyer-1")
                .productName("Tomatoes")
                .status(Order.OrderStatus.CONFIRMED)
                .build();

        when(orderRepository.findById("order-1")).thenReturn(Mono.just(pendingOrder));
        when(orderRepository.save(any(Order.class))).thenReturn(Mono.just(confirmedOrder));
        doNothing().when(eventPublisher).publishStatusChanged(any(Order.class));

        StepVerifier.create(orderService.updateStatus("order-1", "farmer-1", Order.OrderStatus.CONFIRMED))
                .assertNext(o -> assertThat(o.getStatus()).isEqualTo(Order.OrderStatus.CONFIRMED))
                .verifyComplete();

        // Kafka event published for status change
        verify(eventPublisher).publishStatusChanged(confirmedOrder);
    }

    @Test
    @DisplayName("updateStatus: wrong farmer returns Unauthorized")
    void updateStatus_unauthorized() {
        Order order = Order.builder()
                .id("order-1")
                .farmerId("farmer-1")
                .status(Order.OrderStatus.PENDING)
                .build();

        when(orderRepository.findById("order-1")).thenReturn(Mono.just(order));

        StepVerifier.create(orderService.updateStatus("order-1", "other-farmer", Order.OrderStatus.CONFIRMED))
                .expectErrorMessage("Unauthorized")
                .verify();

        verify(orderRepository, never()).save(any());
        verify(eventPublisher, never()).publishStatusChanged(any());
    }

    @Test
    @DisplayName("updateStatus: order not found returns error")
    void updateStatus_notFound() {
        when(orderRepository.findById("bad-id")).thenReturn(Mono.empty());

        StepVerifier.create(orderService.updateStatus("bad-id", "farmer-1", Order.OrderStatus.CONFIRMED))
                .expectErrorMessage("Order not found")
                .verify();
    }
}
