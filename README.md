# reciclab2b-stats

A small Spring Boot microservice that gives [ReciclaB2B](https://github.com/JuanMiguelAbellan/reciclab2b) a suggested
price per ton when a producer creates a new offer, plus basic market stats (volume and
average price per material). It's a companion service to that Laravel app, not a
standalone product — the goal was to add a real Java/Spring Boot + SQL backend to my
portfolio, since that's the stack most "junior backend" job postings actually test for,
while keeping it honestly scoped instead of bolting it onto ReciclaB2B's own database.

## Why a separate service instead of reading ReciclaB2B's database directly

Two systems sharing one database is a well-known trap: either one changes its schema and
silently breaks the other. Instead, ReciclaB2B pushes events to this service over HTTP
(`POST /webhooks/offer-events`, `POST /webhooks/order-events`) whenever an offer is
published/closed or an order is completed. This service keeps its own Postgres database
and never touches ReciclaB2B's MySQL one. The trade-off is real: an event can only reach
this service if the webhook call actually fires and succeeds, so this service's view of
the market can lag or miss events if ReciclaB2B's call fails silently (see Limitations).

## What it does

- **Price suggestion** (`GET /api/price-suggestions?material=carton&generation_year=2026`):
  a median price per ton, computed from real completed orders in the last `lookback-days`
  (90 by default). A completed order is money that actually changed hands, which is a
  stronger signal than an asking price nobody has accepted — so completed orders are used
  first, and only when there are fewer than 3 of them does it fall back to recent
  *published* offers. With fewer than 3 of either, it says `"insufficient_data"` instead
  of guessing from too little.
- **Market stats** (`GET /api/market-stats?material=carton`): offers published, orders
  completed, average completed price, total volume (published and completed), over the
  same lookback window.
- **Webhooks** (`POST /webhooks/offer-events`, `POST /webhooks/order-events`): how
  ReciclaB2B feeds this service. Both are idempotent on `(external_offer_id, event_type)`
  / `external_order_id` — a retry after a timeout returns `200 OK` instead of creating a
  duplicate row, which matters because an at-least-once webhook sender *will* retry.

## Stack

Java 21, Spring Boot 4, Spring Data JPA, PostgreSQL, Flyway (hand-written SQL
migrations, same approach as `reservas` and `tablero`), Testcontainers for integration
tests against a real Postgres instead of H2 (so a type mismatch between the JPA mapping
and the actual Postgres column — which happened once while building this, see below —
gets caught by the test suite, not in production).

## Running locally

```bash
docker compose up -d          # Postgres on localhost:5433
./mvnw spring-boot:run         # app on localhost:8080, runs Flyway migrations on boot
```

Every `/webhooks/**` call needs an `X-Api-Key` header matching `stats.api-key`
(env var `STATS_API_KEY`, defaults to `dev-local-key` locally). Example:

```bash
curl -X POST localhost:8080/webhooks/offer-events \
  -H "Content-Type: application/json" -H "X-Api-Key: dev-local-key" \
  -d '{"external_offer_id":1,"event_type":"published","material":"carton",
       "quantity_tons":5.0,"price_per_ton":180.0,"generation_year":2026,
       "province":"Huesca","occurred_at":"2026-10-21T10:00:00Z"}'
```

## Tests

```bash
./mvnw test
```

16 tests: unit tests for the price-suggestion/median logic and the stats aggregation
(Mockito, no database), plus an end-to-end integration test (`WebhookAndStatsIT`) that
spins up a real Postgres via Testcontainers and exercises the full
webhook-in → query-out flow, including the idempotency retry case, the API-key auth
rejection, and the "not enough data" honesty case.

## Things that surprised me while building this

- **Column type mismatch Hibernate caught, H2 wouldn't have**: the first Flyway migration
  declared `generation_year SMALLINT`, mapped in the entity as `Integer`. Hibernate's
  schema *validation* (not H2's auto-create-anything behavior) failed the test suite
  immediately with `wrong column type encountered... found [int2], but expecting
  [integer]`. This is exactly the kind of real-database bug a lot of beginner Spring
  Boot tutorials never surface because they default to H2's loose typing. Fixed by
  using `INTEGER` in the migration.
- **Ambiguous constructor injection fails silently as "no default constructor"**: once a
  service class had two constructors (a real one plus a package-private one for tests
  to inject a fixed `Clock`), Spring refused to autowire it and the error message
  (`No default constructor found`) didn't mention the real cause at all. Needed an
  explicit `@Autowired` on the constructor meant for Spring.
- **Spring Boot 4 split autoconfiguration into many small modules.** `flyway-core` alone
  wasn't enough to get Flyway running on startup — needed the separate
  `spring-boot-flyway` artifact too. Worth checking for any Boot starter that "should
  just work" via auto-configuration if it silently does nothing.

## Known limitations

- **No retry queue on the Laravel side yet.** The plan (see the ReciclaB2B repo) is to
  fire the webhook call from a queued listener with the fire-and-forget pattern Laravel
  already uses elsewhere, so a failed call doesn't block the user-facing publish/complete
  action — but it also means a failed call that never gets retried is simply missing
  from this service's data, with no backfill mechanism yet.
- **No authentication beyond a static API key.** Reasonable for a single trusted caller
  (Laravel) that I also control, not something I'd ship for a public-facing API.
- **Price suggestion doesn't weight by recency or volume** — every event in the lookback
  window counts equally in the median. A proper implementation would likely weight
  recent, larger transactions more.
- **No pagination or rate limiting** on the webhook endpoints — fine at the traffic this
  demo app actually sees, not something I'd leave unaddressed at real scale.
