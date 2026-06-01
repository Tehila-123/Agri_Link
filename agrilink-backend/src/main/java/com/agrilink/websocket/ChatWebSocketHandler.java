package com.agrilink.websocket;

import com.agrilink.dto.MessageRequest;
import com.agrilink.event.EventBus;
import com.agrilink.security.JwtUtil;
import com.agrilink.service.MessageService;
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
 * Bidirectional WebSocket chat handler.
 *
 * INBOUND  (client → server): JSON { receiverId, content }
 *   Saved to MongoDB, published to EventBus.
 *   Subscribed with onErrorContinue so one bad frame never kills the session.
 *
 * OUTBOUND (server → client): EventBus stream filtered for this user.
 *   Kept alive independently — does NOT terminate when inbound is idle.
 *
 * Key fix: inbound is subscribed in the background (fire-and-forget via
 * session.receive().subscribe()), while session.send(outbound) drives the
 * session lifecycle. This way the outbound stream stays open as long as the
 * WebSocket connection is open, regardless of whether the client is sending.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler implements WebSocketHandler {

    private final EventBus       eventBus;
    private final JwtUtil        jwtUtil;
    private final ObjectMapper   objectMapper;
    private final MessageService messageService;

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        final String userId = extractUserId(session.getHandshakeInfo().getUri().getQuery());
        log.info("Chat WS connected  session={} userId={}", session.getId(), userId);

        if (userId == null) {
            log.warn("Chat WS rejected — no valid token");
            return session.close();
        }

        // ── INBOUND ────────────────────────────────────────────────────────────
        // Subscribe in the background. Each TEXT frame is parsed and saved.
        // onErrorContinue keeps the subscription alive after any single-frame error.
        session.receive()
                .filter(wsMsg -> wsMsg.getType() == WebSocketMessage.Type.TEXT)
                .flatMap(wsMsg -> {
                    String payload = wsMsg.getPayloadAsText();
                    try {
                        MessageRequest req = objectMapper.readValue(payload, MessageRequest.class);
                        if (userId.equals(req.getReceiverId())) {
                            log.warn("Self-message rejected userId={}", userId);
                            return Mono.empty();
                        }
                        return messageService.sendMessage(userId, req)
                                .doOnSuccess(m -> log.debug("WS msg saved id={}", m.getId()))
                                .onErrorResume(e -> {
                                    log.error("WS save failed: {}", e.getMessage());
                                    return Mono.empty();
                                });
                    } catch (Exception e) {
                        log.error("WS parse failed: {}", e.getMessage());
                        return Mono.empty();
                    }
                })
                .subscribe(
                        msg -> { /* saved — EventBus handles delivery */ },
                        err -> log.error("WS inbound error session={}: {}", session.getId(), err.getMessage())
                );

        // ── OUTBOUND ───────────────────────────────────────────────────────────
        // This drives the session lifecycle. It stays open until the client
        // disconnects or the server closes the session.
        Flux<WebSocketMessage> outbound = eventBus.getMessages()
                .filter(msg -> userId.equals(msg.getReceiverId()) || userId.equals(msg.getSenderId()))
                .map(msg -> {
                    try {
                        return session.textMessage(objectMapper.writeValueAsString(msg));
                    } catch (Exception e) {
                        log.error("WS serialise error: {}", e.getMessage());
                        return session.textMessage("{}");
                    }
                });

        return session.send(outbound)
                .doFinally(sig ->
                        log.info("Chat WS disconnected session={} signal={}", session.getId(), sig));
    }

    private String extractUserId(String query) {
        if (query == null) return null;
        for (String param : query.split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && "token".equals(kv[0])) {
                try { return jwtUtil.extractUserId(kv[1]); }
                catch (Exception e) { return null; }
            }
        }
        return null;
    }
}
