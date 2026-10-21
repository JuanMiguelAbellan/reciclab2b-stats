package com.jmabellan.reciclab2bstats.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.jmabellan.reciclab2bstats.domain.Material;
import com.jmabellan.reciclab2bstats.domain.OfferEvent;
import com.jmabellan.reciclab2bstats.domain.OfferEventType;
import com.jmabellan.reciclab2bstats.domain.OrderEvent;
import com.jmabellan.reciclab2bstats.repository.OfferEventRepository;
import com.jmabellan.reciclab2bstats.repository.OrderEventRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PriceSuggestionServiceTest {

    private static final int LOOKBACK_DAYS = 90;
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-10-21T10:00:00Z"), ZoneOffset.UTC);

    @Mock
    private OrderEventRepository orderEvents;

    @Mock
    private OfferEventRepository offerEvents;

    private PriceSuggestionService service;

    @BeforeEach
    void setUp() {
        service = new PriceSuggestionService(orderEvents, offerEvents, LOOKBACK_DAYS, FIXED_CLOCK);
    }

    @Test
    void usesCompletedOrdersWhenThereAreEnoughOfThem() {
        List<OrderEvent> orders = List.of(
                orderWithPrice("170.00", 2026),
                orderWithPrice("180.00", 2026),
                orderWithPrice("190.00", 2026));
        when(orderEvents.findByMaterialAndOccurredAtAfterOrderByOccurredAtDesc(eq(Material.CARTON), any()))
                .thenReturn(orders);

        PriceSuggestionResponse response = service.suggest(Material.CARTON, null);

        assertThat(response.source()).isEqualTo(PriceSource.COMPLETED_ORDERS);
        assertThat(response.suggestedPricePerTon()).isEqualByComparingTo("180.00");
        assertThat(response.sampleSize()).isEqualTo(3);
    }

    @Test
    void averagesTheTwoMiddleValuesForAnEvenSample() {
        List<OrderEvent> orders = List.of(
                orderWithPrice("100.00", 2026),
                orderWithPrice("200.00", 2026),
                orderWithPrice("300.00", 2026),
                orderWithPrice("400.00", 2026));
        when(orderEvents.findByMaterialAndOccurredAtAfterOrderByOccurredAtDesc(eq(Material.CARTON), any()))
                .thenReturn(orders);

        PriceSuggestionResponse response = service.suggest(Material.CARTON, null);

        // median of 100/200/300/400 is (200+300)/2 = 250.00
        assertThat(response.suggestedPricePerTon()).isEqualByComparingTo("250.00");
    }

    @Test
    void fallsBackToPublishedOffersWhenTooFewCompletedOrders() {
        when(orderEvents.findByMaterialAndOccurredAtAfterOrderByOccurredAtDesc(eq(Material.PLASTICO), any()))
                .thenReturn(List.of(orderWithPrice("50.00", 2026))); // only 1, below MIN_SAMPLE_SIZE

        List<OfferEvent> offers = List.of(
                offerWithPrice("60.00", 2026), offerWithPrice("65.00", 2026), offerWithPrice("70.00", 2026));
        when(offerEvents.findByMaterialAndEventTypeAndOccurredAtAfterOrderByOccurredAtDesc(
                        eq(Material.PLASTICO), eq(OfferEventType.PUBLISHED), any()))
                .thenReturn(offers);

        PriceSuggestionResponse response = service.suggest(Material.PLASTICO, null);

        assertThat(response.source()).isEqualTo(PriceSource.PUBLISHED_OFFERS);
        assertThat(response.suggestedPricePerTon()).isEqualByComparingTo("65.00");
    }

    @Test
    void reportsInsufficientDataHonestlyInsteadOfGuessing() {
        when(orderEvents.findByMaterialAndOccurredAtAfterOrderByOccurredAtDesc(eq(Material.CARTON), any()))
                .thenReturn(List.of());
        when(offerEvents.findByMaterialAndEventTypeAndOccurredAtAfterOrderByOccurredAtDesc(
                        eq(Material.CARTON), eq(OfferEventType.PUBLISHED), any()))
                .thenReturn(List.of(offerWithPrice("60.00", 2026)));

        PriceSuggestionResponse response = service.suggest(Material.CARTON, null);

        assertThat(response.source()).isEqualTo(PriceSource.INSUFFICIENT_DATA);
        assertThat(response.suggestedPricePerTon()).isNull();
        assertThat(response.sampleSize()).isEqualTo(1);
    }

    @Test
    void filtersByGenerationYearWhenProvided() {
        List<OrderEvent> orders = List.of(
                orderWithPrice("100.00", 2025), // different year, should be excluded
                orderWithPrice("200.00", 2026),
                orderWithPrice("210.00", 2026),
                orderWithPrice("220.00", 2026));
        when(orderEvents.findByMaterialAndOccurredAtAfterOrderByOccurredAtDesc(eq(Material.CARTON), any()))
                .thenReturn(orders);

        PriceSuggestionResponse response = service.suggest(Material.CARTON, 2026);

        assertThat(response.sampleSize()).isEqualTo(3);
        assertThat(response.suggestedPricePerTon()).isEqualByComparingTo("210.00");
    }

    private static OrderEvent orderWithPrice(String price, int generationYear) {
        return new OrderEvent(
                1L, 1L, Material.CARTON, new BigDecimal("5.00"), new BigDecimal(price), generationYear, Instant.now());
    }

    private static OfferEvent offerWithPrice(String price, int generationYear) {
        return new OfferEvent(
                1L,
                OfferEventType.PUBLISHED,
                Material.CARTON,
                new BigDecimal("5.00"),
                new BigDecimal(price),
                generationYear,
                "Huesca",
                Instant.now());
    }
}
