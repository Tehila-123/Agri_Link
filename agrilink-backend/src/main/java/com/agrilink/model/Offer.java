package com.agrilink.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "offers")
public class Offer {

    @Id
    private String id;

    private String buyerId;
    private String buyerName;
    private String farmerId;
    private String productId;
    private String productName;

    private BigDecimal offeredPrice;
    private Integer quantity;

    @Builder.Default
    private OfferStatus status = OfferStatus.PENDING;

    private String message;

    @Builder.Default
    private Instant createdAt = Instant.now();

    private Instant updatedAt;

    public enum OfferStatus {
        PENDING, ACCEPTED, REJECTED
    }
}
