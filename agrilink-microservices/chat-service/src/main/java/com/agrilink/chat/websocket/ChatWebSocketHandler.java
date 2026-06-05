package com.agrilink.chat.websocket;

import com.agrilink.chat.service.ChatService;
import com.fasterxml.jackson.databind.JsonNode;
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
 * Bidirectional WebSocket handler for chat-service.
 *
 * Token is passed as query param: /ws/chat?token=JWT
 * Gateway forwards X-User-Id / X-User-Name as headers — we read them from
 * the handshake attributes set by a pre-filter.
 *
 * INBOUND:  { receiverId, receiverName, content }
 * OUTBOUND: all messages for this user from the in-process EventBus
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler implements WebSocketHandler {

    private final ChatService  chatService;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(WebSocketSession session) {
        // Identity comes from query params (set by client after JWT validation at gateway)
        String query     = session.getHandshakeInfo().getUri().getQuery();
        String senderId  = extractParam(query, "userId");
        String senderName = extractParam(query, "userName");

        if (senderId == null) {
            log.warn("Chat WS rejected — missing userId param");
            return session.close();
        }

        log.info("Chat WS connected session={} userId={}", session.getId(), senderId);

        // INBOUND: frames sent by this client
        final String finalSenderId = senderId;
        final String finalSenderName = senderName != null ? senderName : "User";

        session.receive()
                .filter(m -> m.getType() == WebSocketMessage.Type.TEXT)
                .flatMap(m -> {
                    try {
                        JsonNode node      = objectMapper.readTree(m.getPayloadAsText());
                        String receiverId  = node.get("receiverId").asText();
                        String receiverName = node.has("receiverName") ? node.get("receiverName").asText() : "User";
                        String content     = node.get("content").asText();
                        return chatService.saveAndBroadcast(finalSenderId, finalSenderName,
                                receiverId, receiverName, content);
                    } catch (Exception e) {
                        log.error("WS parse error: {}", e.getMessage());
                        return Mono.empty();
                    }
                })
                .subscribe(
                    msg -> {},
                    err -> log.error("WS inbound error: {}", err.getMessage())
                );

        // OUTBOUND: push messages belonging to this user
        Flux<WebSocketMessage> outbound = chatService.stream()
                .filter(msg -> finalSenderId.equals(msg.getReceiverId())
                            || finalSenderId.equals(msg.getSenderId()))
                .map(msg -> {
                    try {
                        return session.textMessage(objectMapper.writeValueAsString(msg));
                    } catch (Exception e) {
                        return session.textMessage("{}");
                    }
                });

        return session.send(outbound)
                .doFinally(sig -> log.info("Chat WS disconnected session={}", session.getId()));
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
