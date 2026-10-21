CREATE TABLE order_events (
    id                 BIGSERIAL PRIMARY KEY,
    external_order_id  BIGINT NOT NULL,
    external_offer_id  BIGINT NOT NULL,
    material           VARCHAR(20) NOT NULL,
    quantity_tons      NUMERIC(10, 2) NOT NULL,
    price_per_ton      NUMERIC(10, 2) NOT NULL,
    generation_year    INTEGER NOT NULL,
    occurred_at        TIMESTAMPTZ NOT NULL,
    received_at        TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- An order is completed at most once; retries from the sender stay idempotent.
    CONSTRAINT uq_order_events_order_id UNIQUE (external_order_id)
);

CREATE INDEX idx_order_events_material_year ON order_events (material, generation_year);
CREATE INDEX idx_order_events_occurred_at ON order_events (occurred_at);
