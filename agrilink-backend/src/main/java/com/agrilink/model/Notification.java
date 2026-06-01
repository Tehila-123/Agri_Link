package com.agrilink.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notifications")
public class Notification {

    @Id
    private String id;

    private String userId;
    private String title;
    private String message;
    private NotificationType type;
    private String referenceId; // offerId, orderId, messageId, etc.

    @Builder.Default
    private boolean isRead = false;

    @Builder.Default
    private Instant createdAt = Instant.now();

    public enum NotificationType {
        NEW_OFFER, OFFER_ACCEPTED, OFFER_REJECTED,
        NEW_MESSAGE, ORDER_STATUS_CHANGE, NEW_PRODUCT
    }
}
