package com.agrilink.product.controller;

import com.agrilink.product.dto.ProductRequest;
import com.agrilink.product.model.Product;
import com.agrilink.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product listing management and search")
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "Get all active products", description = "Returns a stream of all active product listings")
    @ApiResponse(responseCode = "200", description = "List of products")
    @GetMapping
    public Flux<Product> getAll() {
        return productService.getAll();
    }

    @Operation(summary = "Get product by ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Product found"),
        @ApiResponse(responseCode = "404", description = "Product not found")
    })
    @GetMapping("/{id}")
    public Mono<Product> getById(
            @Parameter(description = "MongoDB product ID") @PathVariable String id) {
        return productService.getById(id);
    }

    @Operation(summary = "Get all products by a specific farmer")
    @GetMapping("/farmer/{farmerId}")
    public Flux<Product> getByFarmer(
            @Parameter(description = "Farmer's user ID") @PathVariable String farmerId) {
        return productService.getByFarmer(farmerId);
    }

    @Operation(
        summary = "Search products",
        description = "Filter by text query, category, location, or price range. Only one filter is applied at a time (priority: query > category > location > price)."
    )
    @GetMapping("/search")
    public Flux<Product> search(
            @Parameter(description = "Text search in name/description") @RequestParam(required = false) String query,
            @Parameter(description = "e.g. Vegetables, Fruits, Grains") @RequestParam(required = false) String category,
            @Parameter(description = "City or region") @RequestParam(required = false) String location,
            @Parameter(description = "Minimum price") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "Maximum price") @RequestParam(required = false) BigDecimal maxPrice) {
        return productService.search(query, category, location, minPrice, maxPrice);
    }

    @Operation(
        summary = "Create a new product listing",
        description = "Only FARMER accounts can create listings. Token must be from a FARMER.",
        security = @SecurityRequirement(name = "Bearer")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Product created"),
        @ApiResponse(responseCode = "400", description = "Validation error or non-farmer role"),
        @ApiResponse(responseCode = "401", description = "Missing or invalid token")
    })
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
        required = true,
        content = @Content(examples = @ExampleObject(value = """
            {
              "name": "Organic Tomatoes",
              "description": "Fresh organic tomatoes from Nairobi",
              "category": "Vegetables",
              "price": 2.50,
              "quantity": 500,
              "unit": "kg",
              "location": "Nairobi, Kenya"
            }
            """))
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Product> create(
            @Valid @RequestBody ProductRequest request,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") String userId,
            @Parameter(hidden = true) @RequestHeader("X-User-Role") String role) {
        if (!"FARMER".equals(role))
            return Mono.error(new RuntimeException("Only farmers can list products"));
        return productService.create(userId, userId, request);
    }

    @Operation(
        summary = "Update a product",
        description = "Only the farmer who owns the product can update it.",
        security = @SecurityRequirement(name = "Bearer")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Product updated"),
        @ApiResponse(responseCode = "403", description = "Not the owner"),
        @ApiResponse(responseCode = "404", description = "Product not found")
    })
    @PutMapping("/{id}")
    public Mono<Product> update(
            @PathVariable String id,
            @Valid @RequestBody ProductRequest request,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") String userId) {
        return productService.update(id, userId, request);
    }

    @Operation(
        summary = "Delete (deactivate) a product",
        description = "Soft-deletes the product by setting active=false.",
        security = @SecurityRequirement(name = "Bearer")
    )
    @ApiResponse(responseCode = "204", description = "Product deactivated")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(
            @PathVariable String id,
            @Parameter(hidden = true) @RequestHeader("X-User-Id") String userId) {
        return productService.delete(id, userId);
    }

    @Operation(
        summary = "Reduce product stock",
        description = "Internal endpoint called by order-service via Feign (synchronous communication). Reduces quantity by the given amount.",
        security = @SecurityRequirement(name = "Bearer")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Stock reduced"),
        @ApiResponse(responseCode = "400", description = "Insufficient stock")
    })
    @PutMapping("/{id}/reduce-stock")
    public Mono<Product> reduceStock(
            @PathVariable String id,
            @Parameter(description = "Quantity to reduce") @RequestParam int quantity) {
        return productService.reduceStock(id, quantity);
    }
}
