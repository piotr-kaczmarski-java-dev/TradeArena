# TradeArena

A multiplayer stock-market trading game: simulated prices, a real order book and matching engine, bots, and a leaderboard. Virtual money and simulated prices only: no real-money trading, no live exchange data.

Overview: `docs/architecture.md`. Decisions: `docs/adr/`. Read the relevant ADR before changing something it covers.

## Modules

- `events` - versioned Kafka event records and their golden files, shared by all services
- `market-data` - price simulator, publishes ticks to Kafka
- `trading` - order REST API, order book, matching engine
- `portfolio` - consumes prices; cash, positions and settlement are planned
- `gateway` - single entry point; authentication and routing are planned

## Commands

- Build and run all tests: `./mvnw verify` (the integration tests need Docker)
- One test class: `./mvnw -pl trading test -Dtest=OrderBookTest`
- Run one service: `./mvnw -pl trading spring-boot:run`
- Local infrastructure: copy `.env.example` to `.env`, set `KAFKA_CLUSTER_ID`, then `docker compose up -d`

## Conventions

- Java 25, Spring Boot 4.1, Maven. Base package `io.github.piotrkaczmarski.tradearena`.
- Records for events and DTOs, constructor injection, no Lombok.
- The matching engine (`trading/.../engine`) is plain Java: no Spring, no I/O.
- Prices are `BigDecimal`. Compare them with `compareTo`, never `equals`.
- Conventional commits, e.g. `feat(trading): ...`.

## Kafka

- Event changes follow ADR 0003: optional fields may be added; a rename, removal or type change goes through expand-contract. Golden-file tests must cover every version.
- Topics are created by infrastructure (`kafka-init` in `compose.yaml`), not by the services (ADR 0005).
- A bad record must not block a partition: it goes to a dead-letter topic.

## Tests

- Every behaviour change comes with a test. A bug fix starts with a failing one.
- Unit tests are `*Test`. Integration tests are `*IT` and use Testcontainers, not in-memory substitutes.
- No fixed sleeps in asynchronous tests: use Awaitility.
- CI must stay green.

## Infrastructure guardrails

- Never commit secrets. `.env` is ignored; `.env.example` holds development placeholders.
- AWS is for short demos only: a budget alert before the first `terraform apply`, and `terraform destroy` right after. Ask before creating anything always-on.
