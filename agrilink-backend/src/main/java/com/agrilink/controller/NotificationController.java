package com.agrilink.controller;

import com.agrilink.model.Notification;
import com.agrilink.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public Flux<Notification> getNotifications(Authentication auth) {
        return notificationService.getUserNotifications(auth.getName());
    }

    @GetMapping("/unread-count")
    public Mono<Map<String, Long>> getUnreadCount(Authentication auth) {
        return notificationService.getUnreadCount(auth.getName())
                .map(count -> Map.of("count", count));
    }

    @PutMapping("/{id}/read")
    public Mono<Notification> markAsRead(@PathVariable String id, Authentication auth) {
        return notificationService.markAsRead(id, auth.getName());
    }
}
