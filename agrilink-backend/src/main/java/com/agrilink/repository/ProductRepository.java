package com.agrilink.repository;

import com.agrilink.model.Product;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.mongodb.repository.Query;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;

public interface ProductRepository extends ReactiveMongoRepository<Product, String> {

    Flux<Product> findByFarmerId(String farmerId);

    Flux<Product> findByActiveTrue();

    Flux<Product> findByCategoryAndActiveTrue(String category);

    Flux<Product> findByLocationContainingIgnoreCaseAndActiveTrue(String location);

    @Query("{ 'active': true, 'price': { $gte: ?0, $lte: ?1 } }")
    Flux<Product> findByPriceRange(BigDecimal minPrice, BigDecimal maxPrice);

    @Query("{ 'active': true, $or: [ { 'name': { $regex: ?0, $options: 'i' } }, { 'description': { $regex: ?0, $options: 'i' } } ] }")
    Flux<Product> searchByNameOrDescription(String query);
}
