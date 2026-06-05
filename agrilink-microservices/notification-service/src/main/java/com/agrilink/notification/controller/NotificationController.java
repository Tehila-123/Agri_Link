package com.agrilink.notification.controller;

import com.agrilink.notification.model.Notification;
import com.agrilink.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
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
    public Flux<Notification> getAll(@RequestHeader("X-User-Id") String userId) {
        return notificationService.getAll(userId);
    }

    @GetMapping("/unread-count")
    public Mono<Map<String, Long>> unreadCount(@RequestHeader("X-User-Id") String userId) {
        return notificationService.unreadCount(userId)
                .map(count -> Map.of("count", count));
    }

    @PutMapping("/{id}/read")
    public Mono<Notification> markRead(
            @PathVariable String id,
            @RequestHeader("X-User-Id") String userId) {
        return notificationService.markRead(id, userId);
    }
}
