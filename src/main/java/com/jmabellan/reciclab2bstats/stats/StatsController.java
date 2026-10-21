package com.jmabellan.reciclab2bstats.stats;

import com.jmabellan.reciclab2bstats.domain.Material;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final PriceSuggestionService priceSuggestionService;
    private final MarketStatsService marketStatsService;

    public StatsController(PriceSuggestionService priceSuggestionService, MarketStatsService marketStatsService) {
        this.priceSuggestionService = priceSuggestionService;
        this.marketStatsService = marketStatsService;
    }

    @GetMapping("/price-suggestions")
    public PriceSuggestionResponse priceSuggestion(
            @RequestParam String material, @RequestParam(required = false, name = "generation_year") Integer generationYear) {
        return priceSuggestionService.suggest(parseMaterial(material), generationYear);
    }

    @GetMapping("/market-stats")
    public MarketStatsResponse marketStats(@RequestParam String material) {
        return marketStatsService.stats(parseMaterial(material));
    }

    private Material parseMaterial(String raw) {
        try {
            return Material.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidMaterialException(raw);
        }
    }
}
