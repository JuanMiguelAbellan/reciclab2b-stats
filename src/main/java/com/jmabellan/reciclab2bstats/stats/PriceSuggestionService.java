package com.jmabellan.reciclab2bstats.stats;

import com.jmabellan.reciclab2bstats.domain.Material;
import com.jmabellan.reciclab2bstats.domain.OfferEvent;
import com.jmabellan.reciclab2bstats.domain.OfferEventType;
import com.jmabellan.reciclab2bstats.domain.OrderEvent;
import com.jmabellan.reciclab2bstats.repository.OfferEventRepository;
import com.jmabellan.reciclab2bstats.repository.OrderEventRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Suggests a price per ton for a new offer.
 *
 * <p>Priority order, deliberately: a completed order is money that actually
 * changed hands for that price, which is a stronger signal than an asking price
 * nobody has accepted yet. Only when there aren't enough completed orders do we
 * fall back to recent published offers, and only when there's neither do we say
 * so honestly instead of guessing from too little data.
 */
@Service
public class PriceSuggestionService {

    static final int MIN_SAMPLE_SIZE = 3;

    private final OrderEventRepository orderEvents;
    private final OfferEventRepository offerEvents;
    private final int lookbackDays;
    private final Clock clock;

    @Autowired
    public PriceSuggestionService(
            OrderEventRepository orderEvents,
            OfferEventRepository offerEvents,
            @Value("${stats.lookback-days}") int lookbackDays) {
        this(orderEvents, offerEvents, lookbackDays, Clock.systemUTC());
    }

    PriceSuggestionService(
            OrderEventRepository orderEvents, OfferEventRepository offerEvents, int lookbackDays, Clock clock) {
        this.orderEvents = orderEvents;
        this.offerEvents = offerEvents;
        this.lookbackDays = lookbackDays;
        this.clock = clock;
    }

    public PriceSuggestionResponse suggest(Material material, Integer generationYear) {
        Instant since = Instant.now(clock).minus(lookbackDays, ChronoUnit.DAYS);

        List<BigDecimal> orderPrices = orderEvents.findByMaterialAndOccurredAtAfterOrderByOccurredAtDesc(
                        material, since)
                .stream()
                .filter(e -> generationYear == null || generationYear.equals(e.getGenerationYear()))
                .map(OrderEvent::getPricePerTon)
                .toList();

        if (orderPrices.size() >= MIN_SAMPLE_SIZE) {
            return new PriceSuggestionResponse(
                    material,
                    generationYear,
                    PriceMath.median(orderPrices),
                    orderPrices.size(),
                    PriceSource.COMPLETED_ORDERS,
                    lookbackDays);
        }

        List<BigDecimal> offerPrices = offerEvents
                .findByMaterialAndEventTypeAndOccurredAtAfterOrderByOccurredAtDesc(
                        material, OfferEventType.PUBLISHED, since)
                .stream()
                .filter(e -> generationYear == null || generationYear.equals(e.getGenerationYear()))
                .map(OfferEvent::getPricePerTon)
                .toList();

        if (offerPrices.size() >= MIN_SAMPLE_SIZE) {
            return new PriceSuggestionResponse(
                    material,
                    generationYear,
                    PriceMath.median(offerPrices),
                    offerPrices.size(),
                    PriceSource.PUBLISHED_OFFERS,
                    lookbackDays);
        }

        int bestSample = Math.max(orderPrices.size(), offerPrices.size());
        return new PriceSuggestionResponse(
                material, generationYear, null, bestSample, PriceSource.INSUFFICIENT_DATA, lookbackDays);
    }
}
