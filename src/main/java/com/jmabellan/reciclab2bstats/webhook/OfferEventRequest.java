package com.jmabellan.reciclab2bstats.webhook;

import com.jmabellan.reciclab2bstats.domain.Material;
import com.jmabellan.reciclab2bstats.domain.OfferEventType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.Instant;

public record OfferEventRequest(
        @NotNull Long externalOfferId,
        @NotNull OfferEventType eventType,
        @NotNull Material material,
        @NotNull @DecimalMin(value = "0.01") BigDecimal quantityTons,
        @NotNull @DecimalMin(value = "0.01") BigDecimal pricePerTon,
        @NotNull Integer generationYear,
        @NotBlank String province,
        @NotNull @PastOrPresent Instant occurredAt) {}
