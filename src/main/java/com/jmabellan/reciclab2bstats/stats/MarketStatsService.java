package com.jmabellan.reciclab2bstats.stats;

import com.jmabellan.reciclab2bstats.domain.Material;
import com.jmabellan.reciclab2bstats.domain.OfferEventType;
import com.jmabellan.reciclab2bstats.repository.OfferEventRepository;
import com.jmabellan.reciclab2bstats.repository.OrderEventRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class MarketStatsService {

    private final OrderEventRepository orderEvents;
    private final OfferEventRepository offerEvents;
    private final int lookbackDays;
    private final Clock clock;

    @Autowired
    public MarketStatsService(
            OrderEventRepository orderEvents,
            OfferEventRepository offerEvents,
            @Value("${stats.lookback-days}") int lookbackDays) {
        this(orderEvents, offerEvents, lookbackDays, Clock.systemUTC());
    }

    MarketStatsService(
            OrderEventRepository orderEvents, OfferEventRepository offerEvents, int lookbackDays, Clock clock) {
        this.orderEvents = orderEvents;
        this.offerEvents = offerEvents;
        this.lookbackDays = lookbackDays;
        this.clock = clock;
    }

    public MarketStatsResponse stats(Material material) {
        Instant since = Instant.now(clock).minus(lookbackDays, ChronoUnit.DAYS);

        long offersPublished =
                offerEvents.countByMaterialAndEventTypeAndOccurredAtAfter(material, OfferEventType.PUBLISHED, since);
        long ordersCompleted = orderEvents.countByMaterialAndOccurredAtAfter(material, since);

        BigDecimal avgCompletedPrice =
                orderEvents.averagePrice(material, since).map(p -> p.setScale(2, java.math.RoundingMode.HALF_UP)).orElse(null);

        BigDecimal totalVolumeCompleted = orderEvents.totalVolume(material, since);
        BigDecimal totalVolumePublished = offerEvents.totalVolume(material, OfferEventType.PUBLISHED, since);

        return new MarketStatsResponse(
                material,
                lookbackDays,
                offersPublished,
                ordersCompleted,
                avgCompletedPrice,
                totalVolumeCompleted,
                totalVolumePublished);
    }
}
