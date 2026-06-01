package com.agrilink.service;

import com.agrilink.dto.ProductRequest;
import com.agrilink.event.EventBus;
import com.agrilink.model.Product;
import com.agrilink.model.ProductEvent;
import com.agrilink.repository.ProductRepository;
import com.agrilink.repository.UserRepository;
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
    private final UserRepository userRepository;
    private final EventBus eventBus;

    public Flux<Product> getAllProducts() {
        return productRepository.findByActiveTrue();
    }

    public Mono<Product> getProductById(String id) {
        return productRepository.findById(id)
                .switchIfEmpty(Mono.error(new RuntimeException("Product not found")));
    }

    public Flux<Product> getProductsByFarmer(String farmerId) {
        return productRepository.findByFarmerId(farmerId);
    }

    public Mono<Product> createProduct(String farmerId, ProductRequest request) {
        return userRepository.findById(farmerId)
                .switchIfEmpty(Mono.error(new RuntimeException("Farmer not found")))
                .flatMap(farmer -> {
                    Product product = Product.builder()
                            .farmerId(farmerId)
                            .farmerName(farmer.getFullName())
                            .name(request.getName())
                            .description(request.getDescription())
                            .category(request.getCategory())
                            .price(request.getPrice())
                            .quantity(request.getQuantity())
                            .unit(request.getUnit())
                            .location(request.getLocation())
                            .imageUrl(request.getImageUrl())
                            .build();
                    return productRepository.save(product);
                })
                .doOnSuccess(product -> eventBus.publishProductEvent(
                        ProductEvent.builder()
                                .type(ProductEvent.EventType.PRODUCT_CREATED)
                                .product(product)
                                .build()
                ));
    }

    public Mono<Product> updateProduct(String productId, String farmerId, ProductRequest request) {
        return productRepository.findById(productId)
                .switchIfEmpty(Mono.error(new RuntimeException("Product not found")))
                .flatMap(product -> {
                    if (!product.getFarmerId().equals(farmerId)) {
                        return Mono.error(new RuntimeException("Unauthorized"));
                    }
                    product.setName(request.getName());
                    product.setDescription(request.getDescription());
                    product.setCategory(request.getCategory());
                    product.setPrice(request.getPrice());
                    product.setQuantity(request.getQuantity());
                    product.setUnit(request.getUnit());
                    product.setLocation(request.getLocation());
                    if (request.getImageUrl() != null) product.setImageUrl(request.getImageUrl());
                    product.setUpdatedAt(Instant.now());
                    return productRepository.save(product);
                })
                .doOnSuccess(product -> eventBus.publishProductEvent(
                        ProductEvent.builder()
                                .type(ProductEvent.EventType.PRODUCT_UPDATED)
                                .product(product)
                                .build()
                ));
    }

    public Mono<Void> deleteProduct(String productId, String farmerId) {
        return productRepository.findById(productId)
                .switchIfEmpty(Mono.error(new RuntimeException("Product not found")))
                .flatMap(product -> {
                    if (!product.getFarmerId().equals(farmerId)) {
                        return Mono.error(new RuntimeException("Unauthorized"));
                    }
                    product.setActive(false);
                    return productRepository.save(product);
                })
                .doOnSuccess(product -> eventBus.publishProductEvent(
                        ProductEvent.builder()
                                .type(ProductEvent.EventType.PRODUCT_DELETED)
                                .product(product)
                                .build()
                ))
                .then();
    }

    public Flux<Product> searchProducts(String query, String category, String location,
                                        BigDecimal minPrice, BigDecimal maxPrice) {
        if (query != null && !query.isBlank()) {
            return productRepository.searchByNameOrDescription(query);
        }
        if (category != null && !category.isBlank()) {
            return productRepository.findByCategoryAndActiveTrue(category);
        }
        if (location != null && !location.isBlank()) {
            return productRepository.findByLocationContainingIgnoreCaseAndActiveTrue(location);
        }
        if (minPrice != null && maxPrice != null) {
            return productRepository.findByPriceRange(minPrice, maxPrice);
        }
        return productRepository.findByActiveTrue();
    }
}
