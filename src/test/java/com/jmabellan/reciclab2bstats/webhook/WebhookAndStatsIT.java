package com.jmabellan.reciclab2bstats.webhook;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jmabellan.reciclab2bstats.TestcontainersConfiguration;
import com.jmabellan.reciclab2bstats.repository.OfferEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = {"stats.api-key=test-api-key", "stats.lookback-days=90"})
class WebhookAndStatsIT {

    private static final String API_KEY_HEADER = "X-Api-Key";
    private static final String API_KEY = "test-api-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OfferEventRepository offerEventRepository;

    @BeforeEach
    void cleanDatabase() {
        offerEventRepository.deleteAll();
    }

    @Test
    void rejectsWebhookCallsWithoutTheApiKey() throws Exception {
        mockMvc.perform(post("/webhooks/offer-events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(offerEventJson(101, "published", "carton", "5.00", "180.00", 2026, "Huesca")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsWebhookCallsWithTheWrongApiKey() throws Exception {
        mockMvc.perform(post("/webhooks/offer-events")
                        .header(API_KEY_HEADER, "not-the-real-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(offerEventJson(101, "published", "carton", "5.00", "180.00", 2026, "Huesca")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsAValidOfferEventAndFeedsItIntoMarketStats() throws Exception {
        mockMvc.perform(post("/webhooks/offer-events")
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(offerEventJson(101, "published", "carton", "5.00", "180.00", 2026, "Huesca")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/market-stats").param("material", "carton").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offers_published").value(1))
                .andExpect(jsonPath("$.total_volume_tons_published").value(5.0));
    }

    @Test
    void retryingTheSameOfferEventIsIdempotent() throws Exception {
        String payload = offerEventJson(202, "published", "carton", "5.00", "180.00", 2026, "Huesca");

        mockMvc.perform(post("/webhooks/offer-events")
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        // Laravel retries after a timeout without knowing whether the first call landed.
        mockMvc.perform(post("/webhooks/offer-events")
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/market-stats").param("material", "carton").header(API_KEY_HEADER, API_KEY))
                .andExpect(jsonPath("$.offers_published").value(1));
    }

    @Test
    void rejectsAWebhookPayloadMissingRequiredFields() throws Exception {
        String invalidPayload =
                """
                {"external_offer_id": 1, "event_type": "published"}
                """;

        mockMvc.perform(post("/webhooks/offer-events")
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_failed"));
    }

    @Test
    void computesAPriceSuggestionFromCompletedOrdersOverPublishedOffers() throws Exception {
        // Three completed orders, median 180.
        postOrderEvent(1, 101, "carton", "5.00", "170.00", 2026);
        postOrderEvent(2, 102, "carton", "5.00", "180.00", 2026);
        postOrderEvent(3, 103, "carton", "5.00", "190.00", 2026);

        // A published offer with a very different price should be ignored: there's
        // already enough completed-order data, which is a stronger signal.
        mockMvc.perform(post("/webhooks/offer-events")
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content(offerEventJson(999, "published", "carton", "5.00", "500.00", 2026, "Huesca")));

        mockMvc.perform(get("/api/price-suggestions")
                        .param("material", "carton")
                        .param("generation_year", "2026")
                        .header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggested_price_per_ton").value(180.00))
                .andExpect(jsonPath("$.source").value("completed_orders"))
                .andExpect(jsonPath("$.sample_size").value(3));
    }

    @Test
    void reportsInsufficientDataWhenThereIsNoHistoryYet() throws Exception {
        mockMvc.perform(get("/api/price-suggestions").param("material", "plastico").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("insufficient_data"))
                .andExpect(jsonPath("$.suggested_price_per_ton", is(nullValue())));
    }

    @Test
    void rejectsAnUnknownMaterial() throws Exception {
        mockMvc.perform(get("/api/price-suggestions").param("material", "madera").header(API_KEY_HEADER, API_KEY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_material"));
    }

    private void postOrderEvent(
            int orderId, int offerId, String material, String quantity, String price, int generationYear)
            throws Exception {
        String payload =
                """
                {
                  "external_order_id": %d,
                  "external_offer_id": %d,
                  "material": "%s",
                  "quantity_tons": %s,
                  "price_per_ton": %s,
                  "generation_year": %d,
                  "occurred_at": "2026-10-20T10:00:00Z"
                }
                """
                        .formatted(orderId, offerId, material, quantity, price, generationYear);

        mockMvc.perform(post("/webhooks/order-events")
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());
    }

    private String offerEventJson(
            int offerId,
            String eventType,
            String material,
            String quantity,
            String price,
            int generationYear,
            String province) {
        return """
                {
                  "external_offer_id": %d,
                  "event_type": "%s",
                  "material": "%s",
                  "quantity_tons": %s,
                  "price_per_ton": %s,
                  "generation_year": %d,
                  "province": "%s",
                  "occurred_at": "2026-10-20T10:00:00Z"
                }
                """
                .formatted(offerId, eventType, material, quantity, price, generationYear, province);
    }
}
