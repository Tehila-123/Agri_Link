package com.agrilink.order.service;

import com.agrilink.order.client.ProductClient;
import com.agrilink.order.dto.OrderRequest;
import com.agrilink.order.dto.ProductResponse;
import com.agrilink.order.event.OrderEventPublisher;
import com.agrilink.order.model.Order;
import com.agrilink.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository     orderRepository;
    private final ProductClient       productClient;       // Feign — synchronous
    private final OrderEventPublisher eventPublisher;      // Kafka  — asynchronous

    public Mono<Order> createOrder(String buyerId, String buyerName, OrderRequest req) {
        return Mono.fromCallable(() -> {
            /*
             * SYNCHRONOUS call via Feign to product-service.
             * We need the current price and stock BEFORE saving the order.
             * This is a blocking call — we wait for the response.
             */
            ProductResponse product = productClient.getProduct(req.getProductId());

            if (product == null || !product.isActive())
                throw new RuntimeException("Product not found or inactive");
            if (product.getQuantity() < req.getQuantity())
                throw new RuntimeException("Insufficient stock. Available: " + product.getQuantity());

            // Reduce stock synchronously — must succeed before order is created
            ProductResponse updated = productClient.reduceStock(req.getProductId(), req.getQuantity());
            if (updated == null)
                throw new RuntimeException("Failed to reserve stock — product-service unavailable");

            BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(req.getQuantity()));

            return Order.builder()
                    .buyerId(buyerId)
                    .buyerName(buyerName)
                    .farmerId(product.getFarmerId())
                    .farmerName(product.getFarmerName())
                    .productId(product.getId())
                    .productName(product.getName())
                    .quantity(req.getQuantity())
                    .totalAmount(total)
                    .deliveryAddress(req.getDeliveryAddress())
                    .notes(req.getNotes())
                    .build();
        })
        .flatMap(orderRepository::save)
        .doOnSuccess(order -> {
            /*
             * ASYNCHRONOUS Kafka event — fire and forget.
             * notification-service will consume this and send alerts.
             * order-service does NOT wait for the notification.
             */
            eventPublisher.publishOrderPlaced(order);
        });
    }

    public Flux<Order> getBuyerOrders(String buyerId) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId);
    }

    public Flux<Order> getFarmerOrders(String farmerId) {
        return orderRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
    }

    public Mono<Order> updateStatus(String orderId, String farmerId, Order.OrderStatus newStatus) {
        return orderRepository.findById(orderId)
                .switchIfEmpty(Mono.error(new RuntimeException("Order not found")))
                .flatMap(order -> {
                    if (!order.getFarmerId().equals(farmerId))
                        return Mono.error(new RuntimeException("Unauthorized"));
                    order.setStatus(newStatus);
                    order.setUpdatedAt(Instant.now());
                    return orderRepository.save(order);
                })
                .doOnSuccess(eventPublisher::publishStatusChanged); // async Kafka event
    }
}
