package com.agrilink.controller;

import com.agrilink.dto.ProductRequest;
import com.agrilink.model.Product;
import com.agrilink.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public Flux<Product> getAllProducts() {
        return productService.getAllProducts();
    }

    @GetMapping("/{id}")
    public Mono<Product> getProduct(@PathVariable String id) {
        return productService.getProductById(id);
    }

    @GetMapping("/farmer/{farmerId}")
    public Flux<Product> getFarmerProducts(@PathVariable String farmerId) {
        return productService.getProductsByFarmer(farmerId);
    }

    @GetMapping("/search")
    public Flux<Product> searchProducts(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {
        return productService.searchProducts(query, category, location, minPrice, maxPrice);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Product> createProduct(@Valid @RequestBody ProductRequest request,
                                        Authentication auth) {
        return productService.createProduct(auth.getName(), request);
    }

    @PutMapping("/{id}")
    public Mono<Product> updateProduct(@PathVariable String id,
                                        @Valid @RequestBody ProductRequest request,
                                        Authentication auth) {
        return productService.updateProduct(id, auth.getName(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteProduct(@PathVariable String id, Authentication auth) {
        return productService.deleteProduct(id, auth.getName());
    }
}
