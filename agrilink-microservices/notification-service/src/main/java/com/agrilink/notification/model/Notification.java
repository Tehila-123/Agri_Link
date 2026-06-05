package com.agrilink.notification.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
@Document(collection = "notifications")
public class Notification {

    @Id private String id;
    private String userId;       // recipient
    private String title;
    private String message;
    private String type;         // ORDER_PLACED, OFFER_CREATED, MESSAGE_SENT, etc.
    private String referenceId;  // orderId / offerId / messageId
    @Builder.Default private boolean isRead = false;
    @Builder.Default private Instant createdAt = Instant.now();
}
