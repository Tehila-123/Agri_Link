package com.agrilink.notification.websocket;

import com.agrilink.notification.event.NotificationEventBus;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Pushes notifications to the browser via WebSocket.
 * Flow: Kafka event → NotificationService.createAndPush()
 *       → NotificationEventBus.publish() → this handler → browser
 *
 * URL: ws://localhost:8086/ws/notifications?userId=<id>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationWebSocketHandler implements WebSocketHandler {

    private final NotificationEventBus eventBus;
    private final ObjectMapper         objectMapper;

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        String userId = extractParam(session.getHandshakeInfo().getUri().getQuery(), "userId");

        if (userId == null) {
            log.warn("Notification WS rejected — missing userId");
            return session.close();
        }

        log.info("Notification WS connected session={} userId={}", session.getId(), userId);

        Flux<WebSocketMessage> outbound = eventBus.stream()
                .filter(n -> userId.equals(n.getUserId()))
                .map(n -> {
                    try {
                        return session.textMessage(objectMapper.writeValueAsString(n));
                    } catch (Exception e) {
                        return session.textMessage("{}");
                    }
                });

        return session.send(outbound)
                .doFinally(sig -> log.info("Notification WS disconnected session={}", session.getId()));
    }

    private String extractParam(String query, String key) {
        if (query == null) return null;
        for (String p : query.split("&")) {
            String[] kv = p.split("=", 2);
            if (kv.length == 2 && key.equals(kv[0])) return kv[1];
        }
        return null;
    }
}
