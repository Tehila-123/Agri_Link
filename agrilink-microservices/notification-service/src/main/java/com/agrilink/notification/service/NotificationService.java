package com.agrilink.notification.service;

import com.agrilink.notification.event.NotificationEventBus;
import com.agrilink.notification.model.Notification;
import com.agrilink.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;
    private final NotificationEventBus   eventBus;

    /**
     * Save notification to MongoDB, then push it to the WebSocket stream.
     * Called by Kafka listeners after consuming events from other services.
     */
    public Mono<Notification> createAndPush(String userId, String title,
                                             String message, String type,
                                             String referenceId) {
        Notification n = Notification.builder()
                .userId(userId).title(title).message(message)
                .type(type).referenceId(referenceId)
                .build();

        return repository.save(n)
                .doOnSuccess(eventBus::publish);   // reactive push to WebSocket stream
    }

    public Flux<Notification> getAll(String userId) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Mono<Long> unreadCount(String userId) {
        return repository.countByUserIdAndIsReadFalse(userId);
    }

    public Mono<Notification> markRead(String id, String userId) {
        return repository.findById(id)
                .switchIfEmpty(Mono.error(new RuntimeException("Not found")))
                .flatMap(n -> {
                    if (!n.getUserId().equals(userId))
                        return Mono.error(new RuntimeException("Unauthorized"));
                    n.setRead(true);
                    return repository.save(n);
                });
    }
}
