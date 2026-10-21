package com.jmabellan.reciclab2bstats.webhook;

import com.jmabellan.reciclab2bstats.domain.OfferEvent;
import com.jmabellan.reciclab2bstats.domain.OrderEvent;
import com.jmabellan.reciclab2bstats.repository.OfferEventRepository;
import com.jmabellan.reciclab2bstats.repository.OrderEventRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Receives lifecycle events from ReciclaB2B (Laravel). Both endpoints are
 * idempotent on the external id + event type: a retry from the sender after a
 * timeout never creates a duplicate row, it just returns the row already saved.
 */
@RestController
@RequestMapping("/webhooks")
public class WebhookController {

    private final OfferEventRepository offerEvents;
    private final OrderEventRepository orderEvents;

    public WebhookController(OfferEventRepository offerEvents, OrderEventRepository orderEvents) {
        this.offerEvents = offerEvents;
        this.orderEvents = orderEvents;
    }

    @PostMapping("/offer-events")
    @Transactional
    public ResponseEntity<Void> receiveOfferEvent(@Valid @RequestBody OfferEventRequest request) {
        boolean alreadyKnown = offerEvents
                .findByExternalOfferIdAndEventType(request.externalOfferId(), request.eventType())
                .isPresent();
        if (alreadyKnown) {
            return ResponseEntity.ok().build();
        }

        offerEvents.save(new OfferEvent(
                request.externalOfferId(),
                request.eventType(),
                request.material(),
                request.quantityTons(),
                request.pricePerTon(),
                request.generationYear(),
                request.province(),
                request.occurredAt()));

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/order-events")
    @Transactional
    public ResponseEntity<Void> receiveOrderEvent(@Valid @RequestBody OrderEventRequest request) {
        boolean alreadyKnown =
                orderEvents.findByExternalOrderId(request.externalOrderId()).isPresent();
        if (alreadyKnown) {
            return ResponseEntity.ok().build();
        }

        orderEvents.save(new OrderEvent(
                request.externalOrderId(),
                request.externalOfferId(),
                request.material(),
                request.quantityTons(),
                request.pricePerTon(),
                request.generationYear(),
                request.occurredAt()));

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
