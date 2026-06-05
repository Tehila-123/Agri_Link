package com.agrilink.order.client;

import com.agrilink.order.dto.ProductResponse;
import org.springframework.stereotype.Component;

/**
 * Feign fallback — runs when product-service is unavailable or returns an error.
 * Returns null so the service layer can handle it gracefully.
 */
@Component
public class ProductClientFallback implements ProductClient {

    @Override
    public ProductResponse getProduct(String productId) {
        return null;   // service layer checks for null and returns Mono.error
    }

    @Override
    public ProductResponse reduceStock(String productId, int quantity) {
        return null;
    }
}
