# Change requests (the "DLC" backlog)

Topics parked to keep the main plan moving (see "Depth: MVP first, then adapt" in `CLAUDE.md`). Each CR is a **concrete change to the app** that makes you use a concept again - spaced repetition, not a reading list.

Pull a CR in when its trigger comes up, at the end of a phase, or as the small option in `/start`. When done: tick it, note the date, and mention it in the work log.

**Size:** S = under 1 session, M = about 1 session, L = 2+ sessions.

## Open

### CR-1 - Consumers ignore stale price ticks
- **Practises:** producer buffering after a broker outage (`delivery.timeout.ms`, the burst of stale ticks), consumer-side defences.
- **Change:** a tick older than N seconds (configurable) is skipped and counted, not applied as the current price.
- **Why parked:** weak answer in the 2026-12-07 mock interview (Q3); no consumer of prices exists yet.
- **Trigger:** Phase 1 Task 4 is done, or the gateway price relay (Phase 4). **Size:** S

### CR-2 - market-data survives Kafka being down at startup
- **Practises:** `max.block.ms`, exceptions thrown by `send()` vs a failed future, what `KafkaTemplate` does with each.
- **Change:** start the app with Kafka stopped; the scheduler must keep running, failures are logged/counted, ticks flow once Kafka is up. Prove it with a test.
- **Why parked:** found in the mock interview; not needed for the Phase 1 MVP.
- **Trigger:** Task 5 (Testcontainers IT) - you can stop the container there. **Size:** S-M

### CR-3 - Rename `price` to `lastPrice` in `PriceTick`
- **Practises:** schema evolution, expand-contract, Kafka retention (old messages stay in the topic), ADR 0003 rules, golden files for v1 and v2.
- **Change:** do the rename for real, in steps, so that at no point does an old or new consumer break. Then decide whether `@JsonProperty("price")` would have been the better call, and why.
- **Why parked:** you answered it well in theory (mock interview Q4); doing it is the next level.
- **Trigger:** after Phase 3, when there are real consumers of `prices` in two services. **Size:** M

### CR-4 - PriceTick test leftovers
- **Practises:** pinning library defaults in tests (Jackson 3), test readability.
- **Change:** test "missing `schemaVersion` fails" (and decide whether it *should* fail); shared helper for reading golden files; explicit imports instead of `Assertions.*`; optionally an exact message match on the missing-price NPE (helpful NPE messages, JEP 358).
- **Why parked:** refinements; the golden-file task's MVP is done.
- **Trigger:** next time you touch `PriceTick`. **Size:** S

### CR-5 - ADR 0004: Kafka topics are owned by infrastructure
- **Practises:** writing down a decision and its alternatives (app-created topics, auto-create, init container).
- **Change:** short ADR from your 2026-12-03 decision.
- **Why parked:** the decision is made and working; the write-up isn't blocking.
- **Trigger:** end of Phase 1. **Size:** S

### CR-6 - Tune volatility for `time-speed: 60`
- **Practises:** volatility scales with the square root of time - worked numbers.
- **Change:** pick sigma so that one tick at the demo speed moves a price by a believable amount (CARS moved +5.5% in one tick).
- **Why parked:** game feel, not learning-critical.
- **Trigger:** before the first browser demo (Phase 4). **Size:** S

### CR-8 - Explicit Kafka producer settings in `market-data`
- **Practises:** the producer properties worth knowing by name - `acks`, `enable.idempotence`, `delivery.timeout.ms`, `max.block.ms`, `linger.ms`/`batch.size` - and Kafka client vs Spring Kafka vs Spring Integration names.
- **Change:** set them explicitly under `spring.kafka.producer.properties` (defaults are fine), one comment each on what it controls; check the effective values in the `ProducerConfig values:` startup log.
- **Why parked:** on 2026-12-10 I couldn't name `max.block.ms` and confused `delivery.timeout.ms` with Spring Integration's `sendTimeout`; not blocking Task 4.
- **Trigger:** with CR-2, or the next time you touch the producer config. **Size:** S

### CR-9 - Cooperative rebalancing in `portfolio`
- **Practises:** eager vs cooperative rebalance (`range` vs `cooperative-sticky` assignor, Kafka 4's new consumer protocol `group.protocol=consumer`), stop-the-world rebalances.
- **Change:** switch the `portfolio` consumer to cooperative rebalancing; repeat the 2026-12-11 Ctrl+C experiment and compare the logs - which partitions get revoked from the instance that stays?
- **Why parked:** seen on 2026-12-11 (instance 1 gave up `prices-1` although only `prices-2` moved); not needed for the Phase 1 MVP.
- **Trigger:** Phase 3, when `portfolio` consumes `trades` and a rebalance pauses settlement. **Size:** S

### CR-10 - Force a duplicate after a crash
- **Practises:** at-least-once delivery, the processing-to-commit window, `AckMode`.
- **Change:** make the listener slow (e.g. a 2 s sleep after logging, behind a flag), `kill -9` mid-sleep, and show the same offset logged by both instances. Then explain what the idempotent consumer will do with it.
- **Why parked:** no duplicate was seen on 2026-12-11 (the window is milliseconds at 0.5 s per tick); the idempotent consumer is Phase 3.
- **Trigger:** right before the Phase 3 idempotent consumer - it's the failing scenario that consumer must survive. **Size:** S

### CR-11 - Poison-pill tick goes to a dead-letter topic
- **Practises:** `ErrorHandlingDeserializer`, `DefaultErrorHandler` and its backoff, non-retryable exceptions, `DeadLetterPublishingRecoverer`, blocking vs non-blocking retry (`@RetryableTopic`).
- **Change:** publish a malformed message to `prices` (e.g. with `kafka-console-producer`); the typed `portfolio` listener must not loop or stall: the record lands in `prices-dlt` with the original topic/partition/offset in its headers, and the following ticks are consumed normally. Prove it in a test.
- **Why parked:** came up on 2026-12-16 (recall question on catch-and-log listeners); the full retry + DLT for trades is a Phase 3 plan item, this is the small first version.
- **Seen for real 2026-12-17:** a `__TypeId__` naming an untrusted class failed in `poll()`; `DefaultErrorHandler` refused it ("cannot process 'SerializationException's directly") and the consumer stayed on `prices-0@27114` while the LAG grew.
- **Trigger:** right after Task 4b step 2 (typed listener). **Size:** S-M - **due now**.

## Done

### CR-7 - TickPublisherTest on strict stubs ✅ 2026-12-09
- **Practises:** Mockito defaults (an unstubbed `CompletableFuture` comes back *completed*, which hid a missing stub on 2026-12-08), `MockitoExtension` and strict stubbing, real objects vs mocks.
- **Change:** move `TickPublisherTest` to `@ExtendWith(MockitoExtension.class)` with `@Mock` fields; check that an unused or mismatched stub now fails loudly; real `SimpleMeterRegistry` in every test; shared setup in `@BeforeEach`; explicit imports instead of `Mockito.*` and inline full class names.
- **Why parked:** the tests work and the mutation check passed; this is refinement, done late in the evening.
- **Trigger:** next time you touch `TickPublisher`, or before writing the Task 4 consumer tests. **Size:** S
- **Outcome:** done in `effc12e`. Found on the way: strict stubs report an argument mismatch only for a stub that has not been used yet, and a `PotentialStubbingProblem` thrown inside `send()` was swallowed by `catch (Exception e)` in `publishTicks()` (test green, counter = 1).
