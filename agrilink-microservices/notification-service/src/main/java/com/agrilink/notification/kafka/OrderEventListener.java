package com.agrilink.notification.kafka;

import com.agrilink.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ASYNCHRONOUS consumer — listens to order events published by order-service.
 *
 * order-service never waits for this. It publishes to Kafka and moves on.
 * notification-service picks them up independently and alerts users.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private final NotificationService notificationService;

    @KafkaListener(topics = "order.placed", groupId = "notification-group")
    public void onOrderPlaced(Map<String, Object> event) {
        log.info("Kafka ← ORDER_PLACED: {}", event);

        String farmerId    = (String) event.get("farmerId");
        String buyerName   = (String) event.get("buyerName");
        String productName = (String) event.get("productName");
        String orderId     = (String) event.get("orderId");

        // Notify the farmer
        notificationService.createAndPush(
                farmerId,
                "New Order Received",
                buyerName + " placed an order for " + productName,
                "ORDER_PLACED",
                orderId
        ).subscribe();
    }

    @KafkaListener(topics = "order.status.changed", groupId = "notification-group")
    public void onOrderStatusChanged(Map<String, Object> event) {
        log.info("Kafka ← ORDER_STATUS_CHANGED: {}", event);

        String buyerId     = (String) event.get("buyerId");
        String productName = (String) event.get("productName");
        String status      = (String) event.get("status");
        String orderId     = (String) event.get("orderId");

        // Notify the buyer
        notificationService.createAndPush(
                buyerId,
                "Order Update",
                "Your order for " + productName + " is now " + status,
                "ORDER_STATUS_CHANGED",
                orderId
        ).subscribe();
    }
}
