package com.agrilink.order.event;

import com.agrilink.order.model.Order;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ASYNCHRONOUS communication — publishes order events to Kafka topics.
 *
 * notification-service subscribes to these topics and sends push alerts.
 * order-service does NOT wait for notifications — fire and forget.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    public static final String TOPIC_ORDER_PLACED        = "order.placed";
    public static final String TOPIC_ORDER_STATUS_CHANGED = "order.status.changed";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishOrderPlaced(Order order) {
        Map<String, Object> event = Map.of(
                "type",        "ORDER_PLACED",
                "orderId",     order.getId(),
                "productName", order.getProductName(),
                "buyerId",     order.getBuyerId(),
                "buyerName",   order.getBuyerName(),
                "farmerId",    order.getFarmerId(),
                "quantity",    order.getQuantity(),
                "totalAmount", order.getTotalAmount().toString()
        );
        kafkaTemplate.send(TOPIC_ORDER_PLACED, order.getId(), event);
        log.info("Kafka → ORDER_PLACED orderId={}", order.getId());
    }

    public void publishStatusChanged(Order order) {
        Map<String, Object> event = Map.of(
                "type",        "ORDER_STATUS_CHANGED",
                "orderId",     order.getId(),
                "productName", order.getProductName(),
                "buyerId",     order.getBuyerId(),
                "farmerId",    order.getFarmerId(),
                "status",      order.getStatus().name()
        );
        kafkaTemplate.send(TOPIC_ORDER_STATUS_CHANGED, order.getId(), event);
        log.info("Kafka → ORDER_STATUS_CHANGED orderId={} status={}", order.getId(), order.getStatus());
    }
}
