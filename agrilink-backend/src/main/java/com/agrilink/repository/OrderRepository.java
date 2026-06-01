package com.agrilink.repository;

import com.agrilink.model.Order;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface OrderRepository extends ReactiveMongoRepository<Order, String> {
    Flux<Order> findByBuyerId(String buyerId);
    Flux<Order> findByFarmerId(String farmerId);
    Flux<Order> findByBuyerIdOrderByCreatedAtDesc(String buyerId);
    Flux<Order> findByFarmerIdOrderByCreatedAtDesc(String farmerId);
}
