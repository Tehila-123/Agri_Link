package com.agrilink.product.controller;

import com.agrilink.product.config.TestSecurityConfig;
import com.agrilink.product.model.Product;
import com.agrilink.product.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Web-layer slice test — only loads the controller.
 * No MongoDB, no Kafka, no Eureka needed.
 * Gateway headers (X-User-Id, X-User-Role) are passed directly.
 * TestSecurityConfig disables CSRF so POST/PUT/DELETE work without tokens.
 */
@WebFluxTest(ProductController.class)
@Import(TestSecurityConfig.class)
class ProductControllerTest {

    @Autowired WebTestClient  webClient;
    @MockBean  ProductService productService;

    private final Product sampleProduct = Product.builder()
            .id("prod-1")
            .farmerId("farmer-1")
            .farmerName("Jane Farmer")
            .name("Organic Tomatoes")
            .category("Vegetables")
            .price(new BigDecimal("2.50"))
            .quantity(100)
            .unit("kg")
            .location("Nairobi")
            .active(true)
            .build();

    @Test
    @DisplayName("GET /api/products — returns all products")
    void getAll_returns200() {
        when(productService.getAll()).thenReturn(Flux.just(sampleProduct));

        webClient.get().uri("/api/products")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].id").isEqualTo("prod-1")
                .jsonPath("$[0].name").isEqualTo("Organic Tomatoes")
                .jsonPath("$[0].price").isEqualTo(2.50);
    }

    @Test
    @DisplayName("GET /api/products/{id} — found returns 200")
    void getById_found() {
        when(productService.getById("prod-1")).thenReturn(Mono.just(sampleProduct));

        webClient.get().uri("/api/products/prod-1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Organic Tomatoes");
    }

    @Test
    @DisplayName("POST /api/products — FARMER creates product, returns 201")
    void create_farmerRole_returns201() {
        when(productService.create(eq("farmer-1"), eq("farmer-1"), any()))
                .thenReturn(Mono.just(sampleProduct));

        webClient.post().uri("/api/products")
                .header("X-User-Id",   "farmer-1")
                .header("X-User-Role", "FARMER")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "name": "Organic Tomatoes",
                          "category": "Vegetables",
                          "price": 2.50,
                          "quantity": 100,
                          "unit": "kg",
                          "location": "Nairobi"
                        }
                        """)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo("prod-1");
    }

    @Test
    @DisplayName("POST /api/products — BUYER role gets 400 error")
    void create_buyerRole_returns400() {
        webClient.post().uri("/api/products")
                .header("X-User-Id",   "buyer-1")
                .header("X-User-Role", "BUYER")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "name": "Tomatoes", "category": "Vegetables",
                          "price": 2.50, "quantity": 100, "location": "Nairobi"
                        }
                        """)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("PUT /api/products/{id}/reduce-stock — reduces quantity")
    void reduceStock_returns200() {
        Product reduced = Product.builder().id("prod-1").quantity(90).build();
        when(productService.reduceStock("prod-1", 10)).thenReturn(Mono.just(reduced));

        webClient.put().uri("/api/products/prod-1/reduce-stock?quantity=10")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.quantity").isEqualTo(90);
    }

    @Test
    @DisplayName("DELETE /api/products/{id} — returns 204")
    void delete_returns204() {
        when(productService.delete("prod-1", "farmer-1")).thenReturn(Mono.empty());

        webClient.delete().uri("/api/products/prod-1")
                .header("X-User-Id", "farmer-1")
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    @DisplayName("GET /api/products/search?category=Vegetables — filters by category")
    void search_byCategory() {
        when(productService.search(null, "Vegetables", null, null, null))
                .thenReturn(Flux.just(sampleProduct));

        webClient.get().uri("/api/products/search?category=Vegetables")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].category").isEqualTo("Vegetables");
    }
}
