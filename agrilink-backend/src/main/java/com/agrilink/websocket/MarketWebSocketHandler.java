package com.agrilink.websocket;

import com.agrilink.event.EventBus;
import com.agrilink.model.ProductEvent;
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
public class MarketWebSocketHandler implements WebSocketHandler {

    private final EventBus eventBus;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        log.info("Market WebSocket connected: {}", session.getId());

        return session.send(
                eventBus.getProductEvents()
                        .map(event -> {
                            try {
                                return objectMapper.writeValueAsString(event);
                            } catch (Exception e) {
                                log.error("Error serializing product event", e);
                                return "{}";
                            }
                        })
                        .map(session::textMessage)
        ).doFinally(sig -> log.info("Market WebSocket disconnected: {}", session.getId()));
    }
}
