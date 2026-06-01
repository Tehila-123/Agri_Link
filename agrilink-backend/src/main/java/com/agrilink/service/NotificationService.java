package com.agrilink.service;

import com.agrilink.event.EventBus;
import com.agrilink.model.Notification;
import com.agrilink.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final EventBus eventBus;

    public Mono<Notification> createAndSend(String userId, String title, String message,
                                             Notification.NotificationType type, String referenceId) {
        Notification notification = Notification.builder()
                .userId(userId)
                .title(title)
                .message(message)
                .type(type)
                .referenceId(referenceId)
                .build();

        return notificationRepository.save(notification)
                .doOnSuccess(eventBus::publishNotification);
    }

    public Flux<Notification> getUserNotifications(String userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public Mono<Notification> markAsRead(String notificationId, String userId) {
        return notificationRepository.findById(notificationId)
                .switchIfEmpty(Mono.error(new RuntimeException("Notification not found")))
                .flatMap(n -> {
                    if (!n.getUserId().equals(userId)) {
                        return Mono.error(new RuntimeException("Unauthorized"));
                    }
                    n.setRead(true);
                    return notificationRepository.save(n);
                });
    }

    public Mono<Long> getUnreadCount(String userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }
}
