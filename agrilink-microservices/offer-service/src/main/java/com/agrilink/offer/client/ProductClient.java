package com.agrilink.offer.client;

import com.agrilink.offer.dto.ProductResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * SYNCHRONOUS Feign call — offer-service needs product details (farmerId, price)
 * before it can save an offer.
 */
@FeignClient(name = "product-service")
public interface ProductClient {
    @GetMapping("/api/products/{id}")
    ProductResponse getProduct(@PathVariable("id") String productId);
}
