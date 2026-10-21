package com.jmabellan.reciclab2bstats.webhook;

import com.jmabellan.reciclab2bstats.domain.Material;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.Instant;

public record OrderEventRequest(
        @NotNull Long externalOrderId,
        @NotNull Long externalOfferId,
        @NotNull Material material,
        @NotNull @DecimalMin(value = "0.01") BigDecimal quantityTons,
        @NotNull @DecimalMin(value = "0.01") BigDecimal pricePerTon,
        @NotNull Integer generationYear,
        @NotNull @PastOrPresent Instant occurredAt) {}
