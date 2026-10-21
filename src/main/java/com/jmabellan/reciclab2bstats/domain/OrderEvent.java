package com.jmabellan.reciclab2bstats.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One row per completed order, fed by ReciclaB2B's webhook when a seller marks an
 * order as completed. Completed-order prices are the realistic "market price"
 * signal (an asking price on an offer is not a transacted one). Matches migration V2.
 */
@Entity
@Table(name = "order_events")
public class OrderEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_order_id", nullable = false, unique = true)
    private Long externalOrderId;

    @Column(name = "external_offer_id", nullable = false)
    private Long externalOfferId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Material material;

    @Column(name = "quantity_tons", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityTons;

    @Column(name = "price_per_ton", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerTon;

    @Column(name = "generation_year", nullable = false)
    private Integer generationYear;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected OrderEvent() {
        // JPA
    }

    public OrderEvent(
            Long externalOrderId,
            Long externalOfferId,
            Material material,
            BigDecimal quantityTons,
            BigDecimal pricePerTon,
            Integer generationYear,
            Instant occurredAt) {
        this.externalOrderId = externalOrderId;
        this.externalOfferId = externalOfferId;
        this.material = material;
        this.quantityTons = quantityTons;
        this.pricePerTon = pricePerTon;
        this.generationYear = generationYear;
        this.occurredAt = occurredAt;
        this.receivedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getExternalOrderId() {
        return externalOrderId;
    }

    public Long getExternalOfferId() {
        return externalOfferId;
    }

    public Material getMaterial() {
        return material;
    }

    public BigDecimal getQuantityTons() {
        return quantityTons;
    }

    public BigDecimal getPricePerTon() {
        return pricePerTon;
    }

    public Integer getGenerationYear() {
        return generationYear;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
