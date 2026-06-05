package com.agrilink.chat.event;

import com.agrilink.chat.model.Message;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ASYNCHRONOUS — publishes message-sent events to Kafka.
 * notification-service consumes this to alert the receiver.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageEventPublisher {

    public static final String TOPIC_MESSAGE_SENT = "message.sent";
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishMessageSent(Message message) {
        kafkaTemplate.send(TOPIC_MESSAGE_SENT, message.getId(), Map.of(
                "type",         "MESSAGE_SENT",
                "messageId",    message.getId(),
                "senderId",     message.getSenderId(),
                "senderName",   message.getSenderName(),
                "receiverId",   message.getReceiverId(),
                "content",      message.getContent()
        ));
        log.info("Kafka → MESSAGE_SENT messageId={}", message.getId());
    }
}
