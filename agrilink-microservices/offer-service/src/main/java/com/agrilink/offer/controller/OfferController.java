package com.agrilink.offer.controller;

import com.agrilink.offer.dto.OfferRequest;
import com.agrilink.offer.model.Offer;
import com.agrilink.offer.service.OfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/offers")
@RequiredArgsConstructor
public class OfferController {

    private final OfferService offerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Offer> create(
            @Valid @RequestBody OfferRequest request,
            @RequestHeader("X-User-Id")   String userId,
            @RequestHeader("X-User-Role") String role,
            @RequestHeader(value = "X-User-Name", defaultValue = "Buyer") String userName) {
        if (!"BUYER".equals(role)) return Mono.error(new RuntimeException("Only buyers can make offers"));
        return offerService.createOffer(userId, userName, request);
    }

    @GetMapping("/buyer")
    public Flux<Offer> getBuyerOffers(@RequestHeader("X-User-Id") String userId) {
        return offerService.getBuyerOffers(userId);
    }

    @GetMapping("/farmer")
    public Flux<Offer> getFarmerOffers(@RequestHeader("X-User-Id") String userId) {
        return offerService.getFarmerOffers(userId);
    }

    @PutMapping("/{id}/accept")
    public Mono<Offer> accept(
            @PathVariable String id,
            @RequestHeader("X-User-Id") String userId) {
        return offerService.accept(id, userId);
    }

    @PutMapping("/{id}/reject")
    public Mono<Offer> reject(
            @PathVariable String id,
            @RequestHeader("X-User-Id") String userId) {
        return offerService.reject(id, userId);
    }
}
