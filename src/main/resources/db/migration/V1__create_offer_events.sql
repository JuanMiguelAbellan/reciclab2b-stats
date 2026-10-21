CREATE TABLE offer_events (
    id                 BIGSERIAL PRIMARY KEY,
    external_offer_id  BIGINT NOT NULL,
    event_type         VARCHAR(20) NOT NULL,
    material           VARCHAR(20) NOT NULL,
    quantity_tons      NUMERIC(10, 2) NOT NULL,
    price_per_ton      NUMERIC(10, 2) NOT NULL,
    generation_year    INTEGER NOT NULL,
    province           VARCHAR(100) NOT NULL,
    occurred_at        TIMESTAMPTZ NOT NULL,
    received_at        TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- An offer is published at most once and closed at most once in this model;
    -- the webhook sender can safely retry without creating duplicates.
    CONSTRAINT uq_offer_events_offer_event_type UNIQUE (external_offer_id, event_type)
);

CREATE INDEX idx_offer_events_material_year ON offer_events (material, generation_year);
CREATE INDEX idx_offer_events_occurred_at ON offer_events (occurred_at);
