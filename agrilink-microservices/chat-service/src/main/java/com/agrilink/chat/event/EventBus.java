package com.agrilink.chat.event;

import com.agrilink.chat.model.Message;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * In-process reactive event bus for WebSocket fan-out within chat-service.
 * Decoupled from Kafka — Kafka handles cross-service notification,
 * this Sink handles real-time delivery within the same service instance.
 */
@Component
public class EventBus {

    private final Sinks.Many<Message> messageSink =
            Sinks.many().multicast().onBackpressureBuffer(256, false);

    public void publish(Message message) {
        messageSink.tryEmitNext(message);
    }

    public Flux<Message> stream() {
        return messageSink.asFlux();
    }
}
