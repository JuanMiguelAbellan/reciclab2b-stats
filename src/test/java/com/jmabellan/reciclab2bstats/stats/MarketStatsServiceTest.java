package com.jmabellan.reciclab2bstats.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.jmabellan.reciclab2bstats.domain.Material;
import com.jmabellan.reciclab2bstats.domain.OfferEventType;
import com.jmabellan.reciclab2bstats.repository.OfferEventRepository;
import com.jmabellan.reciclab2bstats.repository.OrderEventRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MarketStatsServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-10-21T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private OrderEventRepository orderEvents;

    @Mock
    private OfferEventRepository offerEvents;

    private MarketStatsService service;

    @BeforeEach
    void setUp() {
        service = new MarketStatsService(orderEvents, offerEvents, 90, FIXED_CLOCK);
    }

    @Test
    void aggregatesCountsAveragesAndVolumesForAMaterial() {
        when(offerEvents.countByMaterialAndEventTypeAndOccurredAtAfter(eq(Material.CARTON), eq(OfferEventType.PUBLISHED), any()))
                .thenReturn(12L);
        when(orderEvents.countByMaterialAndOccurredAtAfter(eq(Material.CARTON), any())).thenReturn(5L);
        when(orderEvents.averagePrice(eq(Material.CARTON), any())).thenReturn(Optional.of(new BigDecimal("182.5")));
        when(orderEvents.totalVolume(eq(Material.CARTON), any())).thenReturn(new BigDecimal("42.50"));
        when(offerEvents.totalVolume(eq(Material.CARTON), eq(OfferEventType.PUBLISHED), any()))
                .thenReturn(new BigDecimal("120.00"));

        MarketStatsResponse response = service.stats(Material.CARTON);

        assertThat(response.offersPublished()).isEqualTo(12L);
        assertThat(response.ordersCompleted()).isEqualTo(5L);
        assertThat(response.avgCompletedPricePerTon()).isEqualByComparingTo("182.50");
        assertThat(response.totalVolumeTonsCompleted()).isEqualByComparingTo("42.50");
        assertThat(response.totalVolumeTonsPublished()).isEqualByComparingTo("120.00");
        assertThat(response.lookbackDays()).isEqualTo(90);
    }

    @Test
    void reportsNullAverageWhenNoOrdersCompletedYet() {
        when(orderEvents.averagePrice(eq(Material.PLASTICO), any())).thenReturn(Optional.empty());
        when(orderEvents.totalVolume(eq(Material.PLASTICO), any())).thenReturn(BigDecimal.ZERO);
        when(offerEvents.totalVolume(eq(Material.PLASTICO), eq(OfferEventType.PUBLISHED), any()))
                .thenReturn(BigDecimal.ZERO);

        MarketStatsResponse response = service.stats(Material.PLASTICO);

        assertThat(response.avgCompletedPricePerTon()).isNull();
    }
}
