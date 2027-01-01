# TradeArena

[![CI](https://github.com/piotr-kaczmarski-java-dev/TradeArena/actions/workflows/ci.yml/badge.svg)](https://github.com/piotr-kaczmarski-java-dev/TradeArena/actions/workflows/ci.yml)

A multiplayer **stock-market trading game**: simulated prices move in real time, and players trade with each other through a real **order book and matching engine**.

Built with Java 25, Spring Boot 4.1, Kafka, PostgreSQL and Testcontainers.

## Status

Work in progress.

| Module | Today | Planned |
|---|---|---|
| `market-data` | Price simulator (drift, volatility, shocks) publishing to Kafka `prices` | |
| `trading` | `POST /orders` with validation; order book with price-time priority, partial fills and multi-level sweeps | Connecting the API to the engine, cancel, trades via a transactional outbox |
| `portfolio` | Typed price consumer with a dead-letter topic | Cash and positions, settlement, leaderboard |
| `gateway` | Skeleton | Keycloak login, routing, WebSocket relay |
| `events` | Versioned event records with golden-file tests | Order and trade events |

An Angular UI, trading bots and a Kubernetes deployment are also planned.

Details: [architecture](docs/architecture.md) · [design decisions](docs/adr/)

## Build and run

Requirements: JDK 25 and Docker. Maven comes with the wrapper.

```bash
./mvnw verify                            # build, unit and integration tests

cp .env.example .env                     # then set KAFKA_CLUSTER_ID as described in the file
docker compose up -d                     # PostgreSQL, Kafka, Keycloak
./mvnw -pl trading spring-boot:run       # http://localhost:8082/actuator/health
```

## How I use AI

I write the core parts myself: the matching engine, the Kafka code, the integration tests and the infrastructure. I use Claude Code as a reviewer and sparring partner, and for supporting code and documentation drafts. The project rules it follows are in [`CLAUDE.md`](CLAUDE.md).

## Ground rules

Virtual money and simulated prices only: no real trading, no live market data. Non-commercial project.
