package com.agrilink.repository;

import com.agrilink.model.Notification;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface NotificationRepository extends ReactiveMongoRepository<Notification, String> {
    Flux<Notification> findByUserIdOrderByCreatedAtDesc(String userId);
    Flux<Notification> findByUserIdAndIsReadFalse(String userId);
    Mono<Long> countByUserIdAndIsReadFalse(String userId);
}
