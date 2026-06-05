package com.agrilink.product.event;

import com.agrilink.product.model.Product;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ASYNCHRONOUS communication — publishes product events to Kafka.
 * Other services (notification-service) consume these topics independently.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public static final String TOPIC_PRODUCT_CREATED = "product.created";
    public static final String TOPIC_PRODUCT_UPDATED = "product.updated";

    public void publishProductCreated(Product product) {
        Map<String, Object> event = Map.of(
                "type",        "PRODUCT_CREATED",
                "productId",   product.getId(),
                "productName", product.getName(),
                "farmerId",    product.getFarmerId(),
                "farmerName",  product.getFarmerName()
        );
        kafkaTemplate.send(TOPIC_PRODUCT_CREATED, product.getId(), event);
        log.info("Published PRODUCT_CREATED for productId={}", product.getId());
    }

    public void publishProductUpdated(Product product) {
        Map<String, Object> event = Map.of(
                "type",        "PRODUCT_UPDATED",
                "productId",   product.getId(),
                "productName", product.getName(),
                "farmerId",    product.getFarmerId()
        );
        kafkaTemplate.send(TOPIC_PRODUCT_UPDATED, product.getId(), event);
        log.info("Published PRODUCT_UPDATED for productId={}", product.getId());
    }
}
