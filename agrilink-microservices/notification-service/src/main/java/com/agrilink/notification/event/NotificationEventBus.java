package com.agrilink.notification.event;

import com.agrilink.notification.model.Notification;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * In-process reactive Sink — after a Notification is saved to MongoDB,
 * it is pushed here so the WebSocket handler can stream it to the browser.
 */
@Component
public class NotificationEventBus {

    private final Sinks.Many<Notification> sink =
            Sinks.many().multicast().onBackpressureBuffer(256, false);

    public void publish(Notification n) {
        sink.tryEmitNext(n);
    }

    public Flux<Notification> stream() {
        return sink.asFlux();
    }
}
