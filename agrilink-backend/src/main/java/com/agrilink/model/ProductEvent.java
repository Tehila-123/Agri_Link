package com.agrilink.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductEvent {

    public enum EventType {
        PRODUCT_CREATED, PRODUCT_UPDATED, PRODUCT_DELETED
    }

    private EventType type;
    private Product product;

    @Builder.Default
    private Instant timestamp = Instant.now();
}
