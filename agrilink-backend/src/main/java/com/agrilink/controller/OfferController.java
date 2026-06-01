package com.agrilink.controller;

import com.agrilink.dto.OfferRequest;
import com.agrilink.model.Offer;
import com.agrilink.service.OfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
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
    public Mono<Offer> createOffer(@Valid @RequestBody OfferRequest request, Authentication auth) {
        return offerService.createOffer(auth.getName(), request);
    }

    @GetMapping("/buyer")
    public Flux<Offer> getBuyerOffers(Authentication auth) {
        return offerService.getBuyerOffers(auth.getName());
    }

    @GetMapping("/farmer")
    public Flux<Offer> getFarmerOffers(Authentication auth) {
        return offerService.getFarmerOffers(auth.getName());
    }

    @PutMapping("/{id}/accept")
    public Mono<Offer> acceptOffer(@PathVariable String id, Authentication auth) {
        return offerService.acceptOffer(id, auth.getName());
    }

    @PutMapping("/{id}/reject")
    public Mono<Offer> rejectOffer(@PathVariable String id, Authentication auth) {
        return offerService.rejectOffer(id, auth.getName());
    }
}
