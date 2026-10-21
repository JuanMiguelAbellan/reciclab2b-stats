package com.jmabellan.reciclab2bstats.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum OfferEventType {
    @JsonProperty("published")
    PUBLISHED,
    @JsonProperty("closed")
    CLOSED,
}
