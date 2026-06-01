package com.agrilink.repository;

import com.agrilink.model.Offer;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

public interface OfferRepository extends ReactiveMongoRepository<Offer, String> {
    Flux<Offer> findByBuyerId(String buyerId);
    Flux<Offer> findByFarmerId(String farmerId);
    Flux<Offer> findByProductId(String productId);
    Flux<Offer> findByFarmerIdAndStatus(String farmerId, Offer.OfferStatus status);
}
