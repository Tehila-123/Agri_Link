package com.agrilink.notification.kafka;

import com.agrilink.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ASYNCHRONOUS consumer — listens to offer events from offer-service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferEventListener {

    private final NotificationService notificationService;

    @KafkaListener(topics = "offer.created", groupId = "notification-group")
    public void onOfferCreated(Map<String, Object> event) {
        log.info("Kafka ← OFFER_CREATED: {}", event);

        String farmerId    = (String) event.get("farmerId");
        String buyerName   = (String) event.get("buyerName");
        String productName = (String) event.get("productName");
        String offeredPrice = (String) event.get("offeredPrice");
        String offerId     = (String) event.get("offerId");

        // Notify the farmer about the new offer
        notificationService.createAndPush(
                farmerId,
                "New Offer Received",
                buyerName + " offered $" + offeredPrice + " for " + productName,
                "OFFER_CREATED",
                offerId
        ).subscribe();
    }

    @KafkaListener(topics = "offer.accepted", groupId = "notification-group")
    public void onOfferAccepted(Map<String, Object> event) {
        log.info("Kafka ← OFFER_ACCEPTED: {}", event);

        String buyerId     = (String) event.get("buyerId");
        String productName = (String) event.get("productName");
        String offerId     = (String) event.get("offerId");

        // Notify the buyer their offer was accepted
        notificationService.createAndPush(
                buyerId,
                "Offer Accepted!",
                "Your offer on " + productName + " was accepted.",
                "OFFER_ACCEPTED",
                offerId
        ).subscribe();
    }

    @KafkaListener(topics = "offer.rejected", groupId = "notification-group")
    public void onOfferRejected(Map<String, Object> event) {
        log.info("Kafka ← OFFER_REJECTED: {}", event);

        String buyerId     = (String) event.get("buyerId");
        String productName = (String) event.get("productName");
        String offerId     = (String) event.get("offerId");

        notificationService.createAndPush(
                buyerId,
                "Offer Rejected",
                "Your offer on " + productName + " was not accepted.",
                "OFFER_REJECTED",
                offerId
        ).subscribe();
    }
}
