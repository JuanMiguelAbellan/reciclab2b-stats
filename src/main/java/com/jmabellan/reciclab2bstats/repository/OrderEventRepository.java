package com.jmabellan.reciclab2bstats.repository;

import com.jmabellan.reciclab2bstats.domain.Material;
import com.jmabellan.reciclab2bstats.domain.OrderEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderEventRepository extends JpaRepository<OrderEvent, Long> {

    Optional<OrderEvent> findByExternalOrderId(Long externalOrderId);

    List<OrderEvent> findByMaterialAndOccurredAtAfterOrderByOccurredAtDesc(Material material, Instant since);

    long countByMaterialAndOccurredAtAfter(Material material, Instant since);

    @Query("select avg(e.pricePerTon) from OrderEvent e where e.material = :material and e.occurredAt > :since")
    Optional<BigDecimal> averagePrice(Material material, Instant since);

    @Query(
            "select coalesce(sum(e.quantityTons), 0) from OrderEvent e "
                    + "where e.material = :material and e.occurredAt > :since")
    BigDecimal totalVolume(Material material, Instant since);
}
