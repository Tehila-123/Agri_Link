package com.agrilink.service;

import com.agrilink.dto.OfferRequest;
import com.agrilink.model.Notification;
import com.agrilink.model.Offer;
import com.agrilink.repository.OfferRepository;
import com.agrilink.repository.ProductRepository;
import com.agrilink.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class OfferService {

    private final OfferRepository offerRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public Mono<Offer> createOffer(String buyerId, OfferRequest request) {
        return Mono.zip(
                userRepository.findById(buyerId).switchIfEmpty(Mono.error(new RuntimeException("Buyer not found"))),
                productRepository.findById(request.getProductId()).switchIfEmpty(Mono.error(new RuntimeException("Product not found")))
        ).flatMap(tuple -> {
            var buyer = tuple.getT1();
            var product = tuple.getT2();

            Offer offer = Offer.builder()
                    .buyerId(buyerId)
                    .buyerName(buyer.getFullName())
                    .farmerId(product.getFarmerId())
                    .productId(product.getId())
                    .productName(product.getName())
                    .offeredPrice(request.getOfferedPrice())
                    .quantity(request.getQuantity())
                    .message(request.getMessage())
                    .build();

            return offerRepository.save(offer)
                    .flatMap(savedOffer ->
                            notificationService.createAndSend(
                                    product.getFarmerId(),
                                    "New Offer Received",
                                    buyer.getFullName() + " made an offer on " + product.getName(),
                                    Notification.NotificationType.NEW_OFFER,
                                    savedOffer.getId()
                            ).thenReturn(savedOffer)
                    );
        });
    }

    public Flux<Offer> getBuyerOffers(String buyerId) {
        return offerRepository.findByBuyerId(buyerId);
    }

    public Flux<Offer> getFarmerOffers(String farmerId) {
        return offerRepository.findByFarmerId(farmerId);
    }

    public Mono<Offer> acceptOffer(String offerId, String farmerId) {
        return offerRepository.findById(offerId)
                .switchIfEmpty(Mono.error(new RuntimeException("Offer not found")))
                .flatMap(offer -> {
                    if (!offer.getFarmerId().equals(farmerId)) {
                        return Mono.error(new RuntimeException("Unauthorized"));
                    }
                    offer.setStatus(Offer.OfferStatus.ACCEPTED);
                    offer.setUpdatedAt(Instant.now());
                    return offerRepository.save(offer);
                })
                .flatMap(offer ->
                        notificationService.createAndSend(
                                offer.getBuyerId(),
                                "Offer Accepted",
                                "Your offer on " + offer.getProductName() + " was accepted!",
                                Notification.NotificationType.OFFER_ACCEPTED,
                                offer.getId()
                        ).thenReturn(offer)
                );
    }

    public Mono<Offer> rejectOffer(String offerId, String farmerId) {
        return offerRepository.findById(offerId)
                .switchIfEmpty(Mono.error(new RuntimeException("Offer not found")))
                .flatMap(offer -> {
                    if (!offer.getFarmerId().equals(farmerId)) {
                        return Mono.error(new RuntimeException("Unauthorized"));
                    }
                    offer.setStatus(Offer.OfferStatus.REJECTED);
                    offer.setUpdatedAt(Instant.now());
                    return offerRepository.save(offer);
                })
                .flatMap(offer ->
                        notificationService.createAndSend(
                                offer.getBuyerId(),
                                "Offer Rejected",
                                "Your offer on " + offer.getProductName() + " was rejected.",
                                Notification.NotificationType.OFFER_REJECTED,
                                offer.getId()
                        ).thenReturn(offer)
                );
    }
}
