package com.agrilink.websocket;

import com.agrilink.event.EventBus;
import com.agrilink.security.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketSession;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationWebSocketHandler implements WebSocketHandler {

    private final EventBus eventBus;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        String token = session.getHandshakeInfo().getUri().getQuery();
        String userId = extractUserId(token);

        log.info("Notification WebSocket connected: session={}, userId={}", session.getId(), userId);

        if (userId == null) {
            return session.close();
        }

        return session.send(
                eventBus.getNotifications()
                        .filter(n -> n.getUserId().equals(userId))
                        .map(n -> {
                            try {
                                return objectMapper.writeValueAsString(n);
                            } catch (Exception e) {
                                return "{}";
                            }
                        })
                        .map(session::textMessage)
        ).doFinally(sig ->
                log.info("Notification WebSocket disconnected: session={}", session.getId()));
    }

    private String extractUserId(String query) {
        if (query == null) return null;
        for (String param : query.split("&")) {
            String[] kv = param.split("=");
            if (kv.length == 2 && kv[0].equals("token")) {
                try {
                    return jwtUtil.extractUserId(kv[1]);
                } catch (Exception e) {
                    return null;
                }
            }
        }
        return null;
    }
}
