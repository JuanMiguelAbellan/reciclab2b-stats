package com.jmabellan.reciclab2bstats.stats;

import com.jmabellan.reciclab2bstats.domain.Material;
import java.math.BigDecimal;

public record PriceSuggestionResponse(
        Material material,
        Integer generationYear,
        BigDecimal suggestedPricePerTon,
        int sampleSize,
        PriceSource source,
        int lookbackDays) {}
