package com.agrilink.offer.service;

import com.agrilink.offer.client.ProductClient;
import com.agrilink.offer.dto.OfferRequest;
import com.agrilink.offer.dto.ProductResponse;
import com.agrilink.offer.event.OfferEventPublisher;
import com.agrilink.offer.model.Offer;
import com.agrilink.offer.repository.OfferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class OfferService {

    private final OfferRepository     offerRepository;
    private final ProductClient       productClient;    // Feign — synchronous
    private final OfferEventPublisher eventPublisher;   // Kafka  — asynchronous

    public Mono<Offer> createOffer(String buyerId, String buyerName, OfferRequest req) {
        return Mono.fromCallable(() -> {
            /*
             * SYNCHRONOUS Feign call — get product details to resolve farmerId.
             * We must know who the farmer is before saving the offer.
             */
            ProductResponse product = productClient.getProduct(req.getProductId());
            if (product == null)
                throw new RuntimeException("Product not found or product-service unavailable");

            return Offer.builder()
                    .buyerId(buyerId)
                    .buyerName(buyerName)
                    .farmerId(product.getFarmerId())
                    .productId(product.getId())
                    .productName(product.getName())
                    .offeredPrice(req.getOfferedPrice())
                    .quantity(req.getQuantity())
                    .message(req.getMessage())
                    .build();
        })
        .flatMap(offerRepository::save)
        .doOnSuccess(offer -> {
            /*
             * ASYNCHRONOUS Kafka event — fire and forget.
             * notification-service will alert the farmer.
             */
            eventPublisher.publishOfferCreated(offer);
        });
    }

    public Flux<Offer> getBuyerOffers(String buyerId) {
        return offerRepository.findByBuyerId(buyerId);
    }

    public Flux<Offer> getFarmerOffers(String farmerId) {
        return offerRepository.findByFarmerId(farmerId);
    }

    public Mono<Offer> accept(String offerId, String farmerId) {
        return offerRepository.findById(offerId)
                .switchIfEmpty(Mono.error(new RuntimeException("Offer not found")))
                .flatMap(offer -> {
                    if (!offer.getFarmerId().equals(farmerId))
                        return Mono.error(new RuntimeException("Unauthorized"));
                    offer.setStatus(Offer.OfferStatus.ACCEPTED);
                    offer.setUpdatedAt(Instant.now());
                    return offerRepository.save(offer);
                })
                .doOnSuccess(eventPublisher::publishOfferAccepted); // async Kafka
    }

    public Mono<Offer> reject(String offerId, String farmerId) {
        return offerRepository.findById(offerId)
                .switchIfEmpty(Mono.error(new RuntimeException("Offer not found")))
                .flatMap(offer -> {
                    if (!offer.getFarmerId().equals(farmerId))
                        return Mono.error(new RuntimeException("Unauthorized"));
                    offer.setStatus(Offer.OfferStatus.REJECTED);
                    offer.setUpdatedAt(Instant.now());
                    return offerRepository.save(offer);
                })
                .doOnSuccess(eventPublisher::publishOfferRejected); // async Kafka
    }
}
