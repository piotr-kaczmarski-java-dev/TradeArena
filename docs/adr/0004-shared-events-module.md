# 0004 - Shared `events` module for Kafka event classes

- **Status:** Accepted
- **Date:** 2026-12-25 (decided 2026-12-10, implemented 2026-12-16)

## Context
`market-data` writes `PriceTick` to Kafka and `portfolio` reads it. More events will follow (`orders`, `trades`, `trade-settled`), so producer and consumer need to agree on the same classes.

If each service has its own copy, the copies can drift apart. Example: someone renames `price` to `lastPrice` in `market-data` only. For the consumer a rename is a new field plus a removed field: `portfolio` ignores the unknown `lastPrice`, gets `price = null`, and the compact constructor of `PriceTick` rejects it. Every new tick fails deserialization and goes to `prices-dlt`. The tests of each service can stay green, because each one tests its own copy, so it shows up only at run time.

TradeArena is one repo, so the approach that small and mid-sized teams use fits well.

## Decision
Kafka event records live in one Maven module, `events`, together with their golden files. Services that produce or consume an event depend on it.

## Alternatives considered
- **A copy per service** - would be OK for one person, but the copies have to be kept in sync by hand.
- **Schema registry + generated code** - my choice for something like 20 teams: schema management is delegated to a separate service, and it can be configured to block breaking changes, which are bound to happen often at that scale. It costs a new piece of architecture, which may not be worth it for a small team.

## Consequences
- Easier: each event is defined once, in its own place. A rename breaks the build or the golden-file tests in CI, not the running consumer.
- Harder: nothing here guards against carelessness. A shared class does not make a breaking change safe: old messages stay in the topic, and an old consumer can run next to a new producer during a deploy. The rules of ADR 0003 (expand-contract, golden files) still apply.
- Revisit when the project outgrows a mid-sized team.
