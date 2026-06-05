package com.agrilink.order.client;

import com.agrilink.order.dto.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * SYNCHRONOUS communication — Feign client that calls product-service.
 *
 * Eureka resolves "product-service" to the actual host:port automatically.
 * This is a blocking HTTP call — order-service WAITS for the response before
 * continuing (used for stock check and stock reduction).
 */
@FeignClient(
    name = "product-service",          // matches spring.application.name in product-service
    fallback = ProductClientFallback.class
)
public interface ProductClient {

    /** Get product details — stock check before placing order */
    @GetMapping("/api/products/{id}")
    ProductResponse getProduct(@PathVariable("id") String productId);

    /** Reduce stock atomically after order is confirmed */
    @PutMapping("/api/products/{id}/reduce-stock")
    ProductResponse reduceStock(
            @PathVariable("id") String productId,
            @RequestParam("quantity") int quantity);
}
