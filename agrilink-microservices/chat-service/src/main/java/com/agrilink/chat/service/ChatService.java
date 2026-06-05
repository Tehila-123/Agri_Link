package com.agrilink.chat.service;

import com.agrilink.chat.event.EventBus;
import com.agrilink.chat.event.MessageEventPublisher;
import com.agrilink.chat.model.Message;
import com.agrilink.chat.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final MessageRepository    messageRepository;
    private final EventBus             eventBus;
    private final MessageEventPublisher eventPublisher;

    public Mono<Message> saveAndBroadcast(String senderId, String senderName,
                                           String receiverId, String receiverName,
                                           String content) {
        if (senderId.equals(receiverId))
            return Mono.error(new RuntimeException("Cannot send a message to yourself"));

        Message msg = Message.builder()
                .senderId(senderId).senderName(senderName)
                .receiverId(receiverId).receiverName(receiverName)
                .content(content)
                .build();

        return messageRepository.save(msg)
                .doOnSuccess(saved -> {
                    eventBus.publish(saved);             // WebSocket push (in-process)
                    eventPublisher.publishMessageSent(saved); // Kafka async notification
                });
    }

    public Flux<Message> getConversation(String userId1, String userId2) {
        return messageRepository.findConversation(userId1, userId2);
    }

    public Flux<Message> stream() {
        return eventBus.stream();
    }
}
