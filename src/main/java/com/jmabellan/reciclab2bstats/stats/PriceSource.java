package com.jmabellan.reciclab2bstats.stats;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum PriceSource {
    @JsonProperty("completed_orders")
    COMPLETED_ORDERS,
    @JsonProperty("published_offers")
    PUBLISHED_OFFERS,
    @JsonProperty("insufficient_data")
    INSUFFICIENT_DATA,
}
