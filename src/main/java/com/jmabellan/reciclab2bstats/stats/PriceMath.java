package com.jmabellan.reciclab2bstats.stats;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure, dependency-free math so the "what's the suggested price" rule can be
 * unit tested without a database.
 */
final class PriceMath {

    private PriceMath() {}

    /** Median of a list of prices. Returns null for an empty list. */
    static BigDecimal median(List<BigDecimal> prices) {
        if (prices.isEmpty()) {
            return null;
        }
        List<BigDecimal> sorted = new ArrayList<>(prices);
        Collections.sort(sorted);

        int size = sorted.size();
        int middle = size / 2;
        if (size % 2 == 1) {
            return sorted.get(middle).setScale(2, RoundingMode.HALF_UP);
        }
        return sorted.get(middle - 1)
                .add(sorted.get(middle))
                .divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
    }
}
