package com.agrilink.order.repository;

import com.agrilink.order.model.Order;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface OrderRepository extends ReactiveMongoRepository<Order, String> {
    Flux<Order> findByBuyerIdOrderByCreatedAtDesc(String buyerId);
    Flux<Order> findByFarmerIdOrderByCreatedAtDesc(String farmerId);
}
