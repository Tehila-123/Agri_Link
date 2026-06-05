package com.agrilink.offer.repository;

import com.agrilink.offer.model.Offer;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface OfferRepository extends ReactiveMongoRepository<Offer, String> {
    Flux<Offer> findByBuyerId(String buyerId);
    Flux<Offer> findByFarmerId(String farmerId);
}
