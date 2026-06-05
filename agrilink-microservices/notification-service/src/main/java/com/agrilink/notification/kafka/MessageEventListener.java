package com.agrilink.notification.kafka;

import com.agrilink.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ASYNCHRONOUS consumer — listens to message events from chat-service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageEventListener {

    private final NotificationService notificationService;

    @KafkaListener(topics = "message.sent", groupId = "notification-group")
    public void onMessageSent(Map<String, Object> event) {
        log.info("Kafka ← MESSAGE_SENT: {}", event);

        String receiverId  = (String) event.get("receiverId");
        String senderName  = (String) event.get("senderName");
        String content     = (String) event.get("content");
        String messageId   = (String) event.get("messageId");

        // Notify the receiver of the new message
        notificationService.createAndPush(
                receiverId,
                "New Message from " + senderName,
                content.length() > 60 ? content.substring(0, 60) + "…" : content,
                "MESSAGE_SENT",
                messageId
        ).subscribe();
    }
}
