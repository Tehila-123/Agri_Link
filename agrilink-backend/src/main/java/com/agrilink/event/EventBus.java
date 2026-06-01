package com.agrilink.event;

import com.agrilink.model.Message;
import com.agrilink.model.Notification;
import com.agrilink.model.ProductEvent;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * Central reactive event bus.
 *
 * multicast().onBackpressureBuffer(capacity, onBufferOverflow, autoCancel=false)
 *   - autoCancel=false  → sink stays alive even when all subscribers disconnect
 *   - onBackpressureBuffer → queues messages; no drops under normal load
 *
 * Each WebSocket handler subscribes to the shared Flux and filters by userId.
 */
@Component
public class EventBus {

    private final Sinks.Many<ProductEvent> productSink =
            Sinks.many().multicast().onBackpressureBuffer(256, false);

    private final Sinks.Many<Message> messageSink =
            Sinks.many().multicast().onBackpressureBuffer(256, false);

    private final Sinks.Many<Notification> notificationSink =
            Sinks.many().multicast().onBackpressureBuffer(256, false);

    public void publishProductEvent(ProductEvent event) {
        productSink.tryEmitNext(event);
    }

    public void publishMessage(Message message) {
        messageSink.tryEmitNext(message);
    }

    public void publishNotification(Notification notification) {
        notificationSink.tryEmitNext(notification);
    }

    public Flux<ProductEvent> getProductEvents() {
        return productSink.asFlux();
    }

    public Flux<Message> getMessages() {
        return messageSink.asFlux();
    }

    public Flux<Notification> getNotifications() {
        return notificationSink.asFlux();
    }
}
