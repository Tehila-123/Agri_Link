package com.agrilink.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Represents a chat contact — the other person in a conversation,
 * with the last message preview and unread count.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContactDTO {
    private String userId;
    private String userName;
    private String lastMessage;
    private Instant lastMessageTime;
    private long unreadCount;
}
