package com.jmabellan.reciclab2bstats.stats;

import com.jmabellan.reciclab2bstats.domain.Material;
import java.math.BigDecimal;

public record MarketStatsResponse(
        Material material,
        int lookbackDays,
        long offersPublished,
        long ordersCompleted,
        BigDecimal avgCompletedPricePerTon,
        BigDecimal totalVolumeTonsCompleted,
        BigDecimal totalVolumeTonsPublished) {}
