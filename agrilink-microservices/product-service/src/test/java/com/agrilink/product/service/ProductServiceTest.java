package com.agrilink.product.service;

import com.agrilink.product.dto.ProductRequest;
import com.agrilink.product.event.ProductEventPublisher;
import com.agrilink.product.model.Product;
import com.agrilink.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository    productRepository;
    @Mock private ProductEventPublisher eventPublisher;

    @InjectMocks private ProductService productService;

    private Product activeProduct;
    private ProductRequest productRequest;

    @BeforeEach
    void setUp() {
        activeProduct = Product.builder()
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

        productRequest = new ProductRequest();
        productRequest.setName("Organic Tomatoes");
        productRequest.setDescription("Fresh organic tomatoes");
        productRequest.setCategory("Vegetables");
        productRequest.setPrice(new BigDecimal("2.50"));
        productRequest.setQuantity(100);
        productRequest.setUnit("kg");
        productRequest.setLocation("Nairobi");
    }

    // ── GET ALL ───────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getAll: returns all active products as Flux")
    void getAll_returnsActiveProducts() {
        Product product2 = Product.builder().id("prod-2").name("Maize").active(true).build();
        when(productRepository.findByActiveTrue()).thenReturn(Flux.just(activeProduct, product2));

        StepVerifier.create(productService.getAll())
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    @DisplayName("getAll: empty repository returns empty Flux")
    void getAll_empty() {
        when(productRepository.findByActiveTrue()).thenReturn(Flux.empty());

        StepVerifier.create(productService.getAll())
                .verifyComplete();
    }

    // ── GET BY ID ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("getById: existing id returns product")
    void getById_found() {
        when(productRepository.findById("prod-1")).thenReturn(Mono.just(activeProduct));

        StepVerifier.create(productService.getById("prod-1"))
                .assertNext(p -> {
                    assertThat(p.getId()).isEqualTo("prod-1");
                    assertThat(p.getName()).isEqualTo("Organic Tomatoes");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("getById: unknown id returns error")
    void getById_notFound() {
        when(productRepository.findById("bad")).thenReturn(Mono.empty());

        StepVerifier.create(productService.getById("bad"))
                .expectErrorMessage("Product not found")
                .verify();
    }

    // ── CREATE ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("create: saves product and publishes Kafka event")
    void create_savesAndPublishesEvent() {
        when(productRepository.save(any(Product.class))).thenReturn(Mono.just(activeProduct));
        doNothing().when(eventPublisher).publishProductCreated(any(Product.class));

        StepVerifier.create(productService.create("farmer-1", "Jane Farmer", productRequest))
                .assertNext(p -> {
                    assertThat(p.getId()).isEqualTo("prod-1");
                    assertThat(p.getFarmerId()).isEqualTo("farmer-1");
                })
                .verifyComplete();

        // Verify async Kafka event was published
        verify(eventPublisher).publishProductCreated(activeProduct);
    }

    // ── UPDATE ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("update: owner can update product")
    void update_success() {
        productRequest.setName("Updated Tomatoes");
        productRequest.setPrice(new BigDecimal("3.00"));

        Product updated = Product.builder()
                .id("prod-1").farmerId("farmer-1")
                .name("Updated Tomatoes").price(new BigDecimal("3.00"))
                .active(true).build();

        when(productRepository.findById("prod-1")).thenReturn(Mono.just(activeProduct));
        when(productRepository.save(any(Product.class))).thenReturn(Mono.just(updated));
        doNothing().when(eventPublisher).publishProductUpdated(any(Product.class));

        StepVerifier.create(productService.update("prod-1", "farmer-1", productRequest))
                .assertNext(p -> assertThat(p.getName()).isEqualTo("Updated Tomatoes"))
                .verifyComplete();
    }

    @Test
    @DisplayName("update: non-owner returns Unauthorized error")
    void update_unauthorized() {
        when(productRepository.findById("prod-1")).thenReturn(Mono.just(activeProduct));

        StepVerifier.create(productService.update("prod-1", "other-farmer", productRequest))
                .expectErrorMessage("Unauthorized")
                .verify();

        verify(productRepository, never()).save(any());
    }

    // ── DELETE ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("delete: soft-deletes by setting active=false")
    void delete_softDeletes() {
        Product softDeleted = Product.builder()
                .id("prod-1").farmerId("farmer-1").active(false).build();

        when(productRepository.findById("prod-1")).thenReturn(Mono.just(activeProduct));
        when(productRepository.save(any(Product.class))).thenReturn(Mono.just(softDeleted));

        StepVerifier.create(productService.delete("prod-1", "farmer-1"))
                .verifyComplete();

        // Verify save was called (with active=false)
        verify(productRepository).save(argThat(p -> !p.isActive()));
    }

    @Test
    @DisplayName("delete: non-owner returns Unauthorized error")
    void delete_unauthorized() {
        when(productRepository.findById("prod-1")).thenReturn(Mono.just(activeProduct));

        StepVerifier.create(productService.delete("prod-1", "wrong-farmer"))
                .expectErrorMessage("Unauthorized")
                .verify();
    }

    // ── REDUCE STOCK ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("reduceStock: sufficient stock reduces quantity correctly")
    void reduceStock_success() {
        Product afterReduction = Product.builder()
                .id("prod-1").farmerId("farmer-1")
                .quantity(90).active(true).build();

        when(productRepository.findById("prod-1")).thenReturn(Mono.just(activeProduct)); // qty=100
        when(productRepository.save(any(Product.class))).thenReturn(Mono.just(afterReduction));

        StepVerifier.create(productService.reduceStock("prod-1", 10))
                .assertNext(p -> assertThat(p.getQuantity()).isEqualTo(90))
                .verifyComplete();

        verify(productRepository).save(argThat(p -> p.getQuantity() == 90));
    }

    @Test
    @DisplayName("reduceStock: insufficient stock returns error")
    void reduceStock_insufficientStock() {
        when(productRepository.findById("prod-1")).thenReturn(Mono.just(activeProduct)); // qty=100

        StepVerifier.create(productService.reduceStock("prod-1", 200))
                .expectErrorMessage("Insufficient stock")
                .verify();

        verify(productRepository, never()).save(any());
    }

    // ── SEARCH ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("search by category returns matching products")
    void search_byCategory() {
        when(productRepository.findByCategoryAndActiveTrue("Vegetables"))
                .thenReturn(Flux.just(activeProduct));

        StepVerifier.create(productService.search(null, "Vegetables", null, null, null))
                .assertNext(p -> assertThat(p.getCategory()).isEqualTo("Vegetables"))
                .verifyComplete();
    }

    @Test
    @DisplayName("search by text delegates to text search")
    void search_byQuery() {
        when(productRepository.searchByText("tomato"))
                .thenReturn(Flux.just(activeProduct));

        StepVerifier.create(productService.search("tomato", null, null, null, null))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    @DisplayName("search by price range delegates to price query")
    void search_byPriceRange() {
        when(productRepository.findByPriceRange(new BigDecimal("1.00"), new BigDecimal("5.00")))
                .thenReturn(Flux.just(activeProduct));

        StepVerifier.create(productService.search(
                null, null, null, new BigDecimal("1.00"), new BigDecimal("5.00")))
                .expectNextCount(1)
                .verifyComplete();
    }
}
