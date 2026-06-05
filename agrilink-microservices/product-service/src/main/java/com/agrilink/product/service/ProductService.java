package com.agrilink.product.service;

import com.agrilink.product.dto.ProductRequest;
import com.agrilink.product.event.ProductEventPublisher;
import com.agrilink.product.model.Product;
import com.agrilink.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductEventPublisher eventPublisher;

    public Flux<Product> getAll()                        { return productRepository.findByActiveTrue(); }
    public Mono<Product> getById(String id)              { return productRepository.findById(id).switchIfEmpty(Mono.error(new RuntimeException("Product not found"))); }
    public Flux<Product> getByFarmer(String farmerId)    { return productRepository.findByFarmerId(farmerId); }

    public Flux<Product> search(String q, String category, String location,
                                BigDecimal minPrice, BigDecimal maxPrice) {
        if (q != null && !q.isBlank())               return productRepository.searchByText(q);
        if (category != null && !category.isBlank()) return productRepository.findByCategoryAndActiveTrue(category);
        if (location != null && !location.isBlank()) return productRepository.findByLocationContainingIgnoreCaseAndActiveTrue(location);
        if (minPrice != null && maxPrice != null)    return productRepository.findByPriceRange(minPrice, maxPrice);
        return productRepository.findByActiveTrue();
    }

    public Mono<Product> create(String farmerId, String farmerName, ProductRequest req) {
        Product p = Product.builder()
                .farmerId(farmerId).farmerName(farmerName)
                .name(req.getName()).description(req.getDescription())
                .category(req.getCategory()).price(req.getPrice())
                .quantity(req.getQuantity()).unit(req.getUnit())
                .location(req.getLocation()).imageUrl(req.getImageUrl())
                .build();
        return productRepository.save(p)
                .doOnSuccess(eventPublisher::publishProductCreated);  // async Kafka event
    }

    public Mono<Product> update(String productId, String farmerId, ProductRequest req) {
        return getById(productId)
                .flatMap(p -> {
                    if (!p.getFarmerId().equals(farmerId)) return Mono.error(new RuntimeException("Unauthorized"));
                    p.setName(req.getName()); p.setDescription(req.getDescription());
                    p.setCategory(req.getCategory()); p.setPrice(req.getPrice());
                    p.setQuantity(req.getQuantity()); p.setUnit(req.getUnit());
                    p.setLocation(req.getLocation()); p.setUpdatedAt(Instant.now());
                    return productRepository.save(p);
                })
                .doOnSuccess(eventPublisher::publishProductUpdated);
    }

    public Mono<Void> delete(String productId, String farmerId) {
        return getById(productId)
                .flatMap(p -> {
                    if (!p.getFarmerId().equals(farmerId)) return Mono.error(new RuntimeException("Unauthorized"));
                    p.setActive(false); p.setUpdatedAt(Instant.now());
                    return productRepository.save(p);
                }).then();
    }

    /** Called by order-service and offer-service via Feign (synchronous) */
    public Mono<Product> reduceStock(String productId, int quantity) {
        return getById(productId)
                .flatMap(p -> {
                    if (p.getQuantity() < quantity) return Mono.error(new RuntimeException("Insufficient stock"));
                    p.setQuantity(p.getQuantity() - quantity);
                    p.setUpdatedAt(Instant.now());
                    return productRepository.save(p);
                });
    }
}
