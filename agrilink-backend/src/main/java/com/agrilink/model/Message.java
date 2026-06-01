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
@Document(collection = "messages")
public class Message {

    @Id
    private String id;

    private String senderId;
    private String senderName;
    private String receiverId;
    private String receiverName;

    private String content;

    @Builder.Default
    private boolean read = false;

    @Builder.Default
    private Instant timestamp = Instant.now();
}
