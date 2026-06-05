package com.agrilink.offer.event;

import com.agrilink.offer.model.Offer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ASYNCHRONOUS Kafka publishing.
 * notification-service listens to these topics independently.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferEventPublisher {

    public static final String TOPIC_OFFER_CREATED  = "offer.created";
    public static final String TOPIC_OFFER_ACCEPTED = "offer.accepted";
    public static final String TOPIC_OFFER_REJECTED = "offer.rejected";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishOfferCreated(Offer offer) {
        kafkaTemplate.send(TOPIC_OFFER_CREATED, offer.getId(), Map.of(
                "type",        "OFFER_CREATED",
                "offerId",     offer.getId(),
                "productName", offer.getProductName(),
                "buyerId",     offer.getBuyerId(),
                "buyerName",   offer.getBuyerName(),
                "farmerId",    offer.getFarmerId(),
                "offeredPrice",offer.getOfferedPrice().toString()
        ));
        log.info("Kafka → OFFER_CREATED offerId={}", offer.getId());
    }

    public void publishOfferAccepted(Offer offer) {
        kafkaTemplate.send(TOPIC_OFFER_ACCEPTED, offer.getId(), Map.of(
                "type",        "OFFER_ACCEPTED",
                "offerId",     offer.getId(),
                "productName", offer.getProductName(),
                "buyerId",     offer.getBuyerId(),
                "farmerId",    offer.getFarmerId()
        ));
    }

    public void publishOfferRejected(Offer offer) {
        kafkaTemplate.send(TOPIC_OFFER_REJECTED, offer.getId(), Map.of(
                "type",        "OFFER_REJECTED",
                "offerId",     offer.getId(),
                "productName", offer.getProductName(),
                "buyerId",     offer.getBuyerId(),
                "farmerId",    offer.getFarmerId()
        ));
    }
}
