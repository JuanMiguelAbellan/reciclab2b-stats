package com.jmabellan.reciclab2bstats.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * One row per (offer, lifecycle event) pair, fed by ReciclaB2B's webhook when an
 * offer is published or closed. Matches migration V1.
 */
@Entity
@Table(
        name = "offer_events",
        uniqueConstraints = @UniqueConstraint(columnNames = {"external_offer_id", "event_type"}))
public class OfferEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_offer_id", nullable = false)
    private Long externalOfferId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20)
    private OfferEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Material material;

    @Column(name = "quantity_tons", nullable = false, precision = 10, scale = 2)
    private BigDecimal quantityTons;

    @Column(name = "price_per_ton", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerTon;

    @Column(name = "generation_year", nullable = false)
    private Integer generationYear;

    @Column(nullable = false, length = 100)
    private String province;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected OfferEvent() {
        // JPA
    }

    public OfferEvent(
            Long externalOfferId,
            OfferEventType eventType,
            Material material,
            BigDecimal quantityTons,
            BigDecimal pricePerTon,
            Integer generationYear,
            String province,
            Instant occurredAt) {
        this.externalOfferId = externalOfferId;
        this.eventType = eventType;
        this.material = material;
        this.quantityTons = quantityTons;
        this.pricePerTon = pricePerTon;
        this.generationYear = generationYear;
        this.province = province;
        this.occurredAt = occurredAt;
        this.receivedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getExternalOfferId() {
        return externalOfferId;
    }

    public OfferEventType getEventType() {
        return eventType;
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

    public String getProvince() {
        return province;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
