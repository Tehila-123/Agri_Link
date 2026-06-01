package com.agrilink.service;

import com.agrilink.dto.OrderRequest;
import com.agrilink.model.Notification;
import com.agrilink.model.Order;
import com.agrilink.repository.OrderRepository;
import com.agrilink.repository.ProductRepository;
import com.agrilink.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public Mono<Order> createOrder(String buyerId, OrderRequest request) {
        return Mono.zip(
                userRepository.findById(buyerId).switchIfEmpty(Mono.error(new RuntimeException("Buyer not found"))),
                productRepository.findById(request.getProductId()).switchIfEmpty(Mono.error(new RuntimeException("Product not found")))
        ).flatMap(tuple -> {
            var buyer = tuple.getT1();
            var product = tuple.getT2();

            if (product.getQuantity() < request.getQuantity()) {
                return Mono.error(new RuntimeException("Insufficient stock"));
            }

            BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(request.getQuantity()));

            Order order = Order.builder()
                    .buyerId(buyerId)
                    .buyerName(buyer.getFullName())
                    .farmerId(product.getFarmerId())
                    .farmerName(product.getFarmerName())
                    .productId(product.getId())
                    .productName(product.getName())
                    .quantity(request.getQuantity())
                    .totalAmount(total)
                    .deliveryAddress(request.getDeliveryAddress())
                    .notes(request.getNotes())
                    .build();

            // Reduce product quantity
            product.setQuantity(product.getQuantity() - request.getQuantity());
            product.setUpdatedAt(Instant.now());

            return productRepository.save(product)
                    .then(orderRepository.save(order))
                    .flatMap(savedOrder ->
                            notificationService.createAndSend(
                                    product.getFarmerId(),
                                    "New Order",
                                    buyer.getFullName() + " placed an order for " + product.getName(),
                                    Notification.NotificationType.ORDER_STATUS_CHANGE,
                                    savedOrder.getId()
                            ).thenReturn(savedOrder)
                    );
        });
    }

    public Flux<Order> getBuyerOrders(String buyerId) {
        return orderRepository.findByBuyerIdOrderByCreatedAtDesc(buyerId);
    }

    public Flux<Order> getFarmerOrders(String farmerId) {
        return orderRepository.findByFarmerIdOrderByCreatedAtDesc(farmerId);
    }

    public Mono<Order> updateOrderStatus(String orderId, String farmerId, Order.OrderStatus status) {
        return orderRepository.findById(orderId)
                .switchIfEmpty(Mono.error(new RuntimeException("Order not found")))
                .flatMap(order -> {
                    if (!order.getFarmerId().equals(farmerId)) {
                        return Mono.error(new RuntimeException("Unauthorized"));
                    }
                    order.setStatus(status);
                    order.setUpdatedAt(Instant.now());
                    return orderRepository.save(order);
                })
                .flatMap(order ->
                        notificationService.createAndSend(
                                order.getBuyerId(),
                                "Order Update",
                                "Your order for " + order.getProductName() + " is now " + order.getStatus(),
                                Notification.NotificationType.ORDER_STATUS_CHANGE,
                                order.getId()
                        ).thenReturn(order)
                );
    }
}
