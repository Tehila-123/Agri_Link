package com.agrilink.service;

import com.agrilink.dto.ContactDTO;
import com.agrilink.dto.MessageRequest;
import com.agrilink.event.EventBus;
import com.agrilink.model.Message;
import com.agrilink.model.Notification;
import com.agrilink.repository.MessageRepository;
import com.agrilink.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final EventBus eventBus;
    private final NotificationService notificationService;

    public Mono<Message> sendMessage(String senderId, MessageRequest request) {
        // Prevent messaging oneself
        if (senderId.equals(request.getReceiverId())) {
            return Mono.error(new RuntimeException("Cannot send a message to yourself"));
        }

        return Mono.zip(
                userRepository.findById(senderId).switchIfEmpty(Mono.error(new RuntimeException("Sender not found"))),
                userRepository.findById(request.getReceiverId()).switchIfEmpty(Mono.error(new RuntimeException("Receiver not found")))
        ).flatMap(tuple -> {
            var sender = tuple.getT1();
            var receiver = tuple.getT2();

            Message message = Message.builder()
                    .senderId(senderId)
                    .senderName(sender.getFullName())
                    .receiverId(request.getReceiverId())
                    .receiverName(receiver.getFullName())
                    .content(request.getContent())
                    .build();

            return messageRepository.save(message)
                    .doOnSuccess(eventBus::publishMessage)
                    .flatMap(savedMsg ->
                            notificationService.createAndSend(
                                    request.getReceiverId(),
                                    "New Message",
                                    sender.getFullName() + ": " + request.getContent(),
                                    Notification.NotificationType.NEW_MESSAGE,
                                    savedMsg.getId()
                            ).thenReturn(savedMsg)
                    );
        });
    }

    public Flux<Message> getConversation(String userId1, String userId2) {
        return messageRepository.findConversation(userId1, userId2);
    }

    /**
     * Returns one ContactDTO per unique conversation partner, ordered by most recent message.
     * Deduplication is done reactively by collecting into a LinkedHashMap keyed by partner ID.
     */
    public Flux<ContactDTO> getContacts(String userId) {
        return messageRepository.findAllByUserId(userId)
                .sort(Comparator.comparing(Message::getTimestamp).reversed())
                .collectList()
                .flatMapMany(messages -> {
                    // Keep only the first (most recent) message per partner
                    Map<String, Message> latestByPartner = new LinkedHashMap<>();
                    for (Message msg : messages) {
                        String partnerId = msg.getSenderId().equals(userId)
                                ? msg.getReceiverId()
                                : msg.getSenderId();
                        latestByPartner.putIfAbsent(partnerId, msg);
                    }

                    return Flux.fromIterable(latestByPartner.entrySet())
                            .flatMap(entry -> {
                                String partnerId = entry.getKey();
                                Message latest = entry.getValue();

                                // Count unread messages from this partner
                                return messageRepository.findConversation(userId, partnerId)
                                        .filter(m -> m.getReceiverId().equals(userId) && !m.isRead())
                                        .count()
                                        .map(unread -> ContactDTO.builder()
                                                .userId(partnerId)
                                                .userName(latest.getSenderId().equals(userId)
                                                        ? latest.getReceiverName()
                                                        : latest.getSenderName())
                                                .lastMessage(latest.getContent())
                                                .lastMessageTime(latest.getTimestamp())
                                                .unreadCount(unread)
                                                .build());
                            });
                });
    }
}
