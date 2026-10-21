package com.jmabellan.reciclab2bstats.repository;

import com.jmabellan.reciclab2bstats.domain.Material;
import com.jmabellan.reciclab2bstats.domain.OfferEvent;
import com.jmabellan.reciclab2bstats.domain.OfferEventType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfferEventRepository extends JpaRepository<OfferEvent, Long> {

    Optional<OfferEvent> findByExternalOfferIdAndEventType(Long externalOfferId, OfferEventType eventType);

    List<OfferEvent> findByMaterialAndEventTypeAndOccurredAtAfterOrderByOccurredAtDesc(
            Material material, OfferEventType eventType, Instant since);

    List<OfferEvent> findByMaterialAndGenerationYearAndEventTypeAndOccurredAtAfterOrderByOccurredAtDesc(
            Material material, Integer generationYear, OfferEventType eventType, Instant since);

    long countByMaterialAndEventTypeAndOccurredAtAfter(Material material, OfferEventType eventType, Instant since);

    @org.springframework.data.jpa.repository.Query(
            "select avg(e.pricePerTon) from OfferEvent e "
                    + "where e.material = :material and e.eventType = :eventType and e.occurredAt > :since")
    Optional<BigDecimal> averagePrice(Material material, OfferEventType eventType, Instant since);

    @org.springframework.data.jpa.repository.Query(
            "select coalesce(sum(e.quantityTons), 0) from OfferEvent e "
                    + "where e.material = :material and e.eventType = :eventType and e.occurredAt > :since")
    BigDecimal totalVolume(Material material, OfferEventType eventType, Instant since);
}
