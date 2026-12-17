# Work log

One entry per session, written by Piotr in his own words (the assistant helps with `/wrap-up`).
This log is a deliverable: revision notes before interviews, and the honest answer to "How do you use AI tools?".

<!-- Template
## YYYY-MM-DD - <topic>
- Built:
- Written by me / by the assistant:
- Learned: (one or two sentences, in my own words)
- Interview question this answers:
- Rejected from AI suggestions, and why:
- Next:
-->

## 2026-11-11 - Repository setup
- Built: Maven multi-module skeleton (market-data, trading, portfolio, gateway) with health endpoints and smoke tests; docs, ADRs and session commands.
- Written by me / by the assistant: all by the assistant (setup only - by agreement).
- Learned: -
- Interview question this answers: -
- Rejected from AI suggestions, and why: -
- Next: Phase 0 tasks - `compose.yaml` and CI, by me.

## 2026-11-12 - Docker Compose: PostgreSQL, Kafka (KRaft), Keycloak
- Built: a Docker Compose file configured with Postgres database, Kafka log service with KRaft consensus for metadata and Keycloak identity provider.
- Written by me / by the assistant: I wrote all the files (`compose.yaml`, `.env.example`, Postgres init script). Assistant: explanations, review, model interview answer.
- Learned: Kafka clients use advertised listeners, retrieved after connecting to the bootstrap.
- Interview question this answers: "Your app connects to Kafka from the host but fails to produce/consume (or works on the host but not from a container) - why?"
- Rejected from AI suggestions, and why: nothing rejected. The assistant flagged a likely permission problem on the Kafka data volume; I didn't change anything, it just worked (a named volume copies the image's directory ownership).
- Next: Phase 0 Task 2 - GitHub Actions CI. Then add `:?` fail-fast to the remaining `.env` variables.

## 2026-11-14 - GitHub Actions CI
- Built: a GitHub CI workflow with jobs and steps that builds and verifies the Maven project. Also `:?` fail-fast on the last `.env` variable in `compose.yaml` and the CI badge in the README.
- Written by me / by the assistant: the whole `ci.yml` was done by me (plus the compose fix and the badge). Assistant: explanations (cache keys, jobs vs steps), two review rounds.
- Learned: how the GitHub cache works and how the ephemeral builds differ from the Jenkins approach.
- Interview question this answers: "Walk me through your CI pipeline: what triggers it, how do you keep it fast (cache key design), and how do you debug a failure that only happens on CI?"
- Rejected from AI suggestions, and why: nothing rejected, but I went beyond them: my own concurrency setup (cancel superseded runs only on PRs, one group per commit on `main`) and a `timeout-minutes` that wasn't suggested.
- Next: fix the Mockito self-attach warning (Surefire `argLine` + `dependency:properties`); link the repo from my GitHub profile README; then Phase 1 - price simulator and the first Kafka producer.

## 2026-11-15 - Mockito javaagent, PriceTick event record
- Built: fixed the Mockito self-attach warning, and added the `PriceTick` record and its unit tests.
- Written by me / by the assistant: I wrote all the code. Assistant: the Phase 1 tasks file (`docs/tasks/phase-1.md`), explanations and review rounds.
- Learned: proper data types for common fields like `Instant` and `BigDecimal`, and the considerations behind them - e.g. `BigDecimal.equals` checks the scale (`100.0` != `100.00`), `compareTo` doesn't. Better naming and structure for unit tests, and how to construct a simple record.
- Interview question this answers: "How do you represent money or prices in Java, and what's the catch with `BigDecimal.equals` in a `HashMap` or a record?" Also: "Mockito warns about self-attaching - why, and how do you fix it?"
- Rejected from AI suggestions, and why: nothing.
- Next: remove the leftover `StringUtils` import from `PriceTick`; then Phase 1 Task 1 - the price simulator (injected `RandomGenerator` and `Clock`, rounding to 2 decimals in the simulator).

## 2026-11-15 - GBM price step
- Built: a simulator for Geometric Brownian Motion, with a test suite.
- Written by me / by the assistant: I wrote everything based on the assistant's advice. Assistant: explanations (normal distribution, log returns, square-root-of-time rule, floating-point underflow) and three review rounds.
- Learned: how GBM works and different methods to implement a simulation for it, especially how the choice of time step can influence the implementation.
- Interview question this answers: "Why do price models use log returns, and why does volatility scale with the square root of time?" Also: "What are NaN, overflow and underflow in `double`, and how do you guard numeric code against them?"
- Rejected from AI suggestions, and why: nothing.
- Next: continue Task 1 - a class holding the instruments, their current prices and an injected `RandomGenerator` (test: same seed gives the same sequence); then drift, shocks, and what happens when a tiny price rounds to `0.00` in `PriceTick`.

## 2026-11-17 - ADR 0003 (JSON for Kafka events), InstrumentPrices
- Built: a class Instruments and a class for management of Instrument prices, and tests for them. Also ADR 0003: JSON for Kafka events, with schema-evolution rules.
- Written by me / by the assistant: I wrote the classes, most but not all tests generated by AI assistant. ADR: reasoning, rules and revisit triggers mine, text drafted by the assistant from my answers. From now on: a few important tests by hand (picked by the assistant), the rest generated.
- Learned: schema evolution with JSON, proper validation and initialization of parameters.
- Interview question this answers: "How do you change an event schema without breaking consumers - and without a schema registry?" (add optional fields only, expand-contract, golden-file tests). Also: "Where should validation live, and why fail at construction rather than on first use?"
- Rejected from AI suggestions, and why: nothing rejected this time.
- Next: replace the real tickers in `InstrumentTest`; finish Task 1 - drift, occasional shocks, tests "prices stay positive over many steps" and "a shock happens with a forced random source"; then Task 3 - the Kafka producer (golden-file test for `PriceTick` by hand).

## 2026-11-18 - Drift and per-instrument parameters
- Built: drift term in the price simulator, per-instrument sigma and drift, tests.
- Written by me / by the assistant: I wrote all the code and tests. Assistant: hints and reviews.
- Learned: proper separation of concerns in test cases, and how to prepare expectations so that they can be easily tested.
- Interview question this answers: "How do you unit-test numeric code without re-implementing the formula in the test?" (isolate one term - sigma = 0 for drift; choose inputs with a known answer like ln 2 -> doubling; compare doubles with a tolerance). Also: "Why does a log-normal model subtract sigma^2/2, and what's the difference between mean and median growth?"
- Rejected from AI suggestions, and why: nothing. My own idea of player trades moving the simulated price is deferred to Phase 4 (bots) - the order book will give market impact for free, and a simulator rule would be exploitable.
- Next: fix the drift/shock mix-up in the `nextPrice` comment, rename `CANCEL_DRIFT`, add an Ito-correction test, update Javadoc and the exception message; then shocks (forced-shock test) and "prices stay positive over many steps".

## 2026-11-23 - Long-run price test, halt threshold
- Built: renamed `shock` to `normalDraw` in `PriceSimulator`; a 1,000,000-tick test that exposed prices rounding to 0.00 in `PriceTick`; a halt threshold in `InstrumentPrices` (price freezes at the last valid value, no automatic re-admission) with a long-run test and Mockito boundary tests (z = -2 stays, z = -3 halts).
- Written by me / by the assistant: I wrote all the code and tests. Assistant: design questions, worked numbers (sigma = 1, T = 278 h, median log drift -139), review.
- Learned: Better understanding of designing long running tests.
- Interview question this answers: "Should a test know about the validation in its collaborators?" (test the unit's contract, not its collaborators' implementation). Also: "Where do you keep mutable runtime state vs immutable configuration?"
- Rejected from AI suggestions, and why: the assistant called my `assertTrue` dead code because `PriceTick` already rejects 0.00 - I defended it: the test checks the contract of `tick()` and still protects it if someone removes the guard in `PriceTick`. That's what mainly stuck with me. Also chose freeze over clamp: the last real price means something, a clamped one just reveals the threshold.
- Next: review items - move `halted` out of the `Instrument` record into `InstrumentPrices` state (one accessor, no config flag); reject NaN/Infinity thresholds; `>=` instead of `>` in the long-run test; an instrument starting below the threshold; remove unused imports and `System.out` (use a logger).

## 2026-11-27 - Shocks, halt state out of Instrument
- Built: shocks per instrument, halt state moved out of `Instrument`, tests for it.
- Written by me / by the assistant: I wrote all the main code and most of the tests. Assistant: the NaN/Infinity threshold test, the stubbing pieces and worked numbers for the forced-shock test, reviews.
- Learned: I learned better ways to separate the layers of data with the `ShockProfile` nested record. I also learned about the importance of immutability of the static members.
- Interview question this answers: "When is a `static` field safe?" (only when it's immutable or stateless - a static set from a constructor is shared by every instance and broke my same-seed test). Also: "Where do you keep immutable configuration vs mutable runtime state?" and "How do you force a rare random event in a unit test?" (inject the random source, stub every draw, isolate the term under test).
- Rejected from AI suggestions, and why: nothing rejected. I kept `u > 1 - p` instead of `u < p` on purpose (a mocked `nextDouble()` returns 0.0, which then means "no shock"), with a comment explaining it for the future me.
- Next: warm-up leftovers - `STEP` back to `final`; validate `rate * dt <= 1` instead of `chancePerHour <= 1`; rename `minPercent`/`maxPercent` to log-returns; one `NANOS_PER_HOUR`, `dtHours` computed once. Then Phase 1 Task 3 - the Kafka producer.

## 2026-11-27 - Shock rate validation, simulator cleanup
- Built: I changed the naming and computation of several parameters so that it now makes sense mathematically and is more clear for the user. I refactored the code to be more component based and have less duplication.
- Written by me / by the assistant: I wrote the production changes, the exception-message fixes and the `rate × dt` boundary test. Assistant: fixed the test units after the `Duration` -> `dtHours` change, generated the negative-magnitude `ShockProfile` tests, explanations (rate vs probability, worked numbers), reviews, the commit.
- Learned: Rate isn't probability. It's good to keep refactors and fixes in separate commits.
- Interview question this answers: "How do you structure commits and PRs - and why keep refactors separate from behaviour changes?" (reviewability, `git bisect`/`revert`, a refactor shouldn't change test assertions). Also: "Your config check depends on two values that live in different classes - where does the validation go?" (where both are known, at startup - here `ratePerHour * dtHours <= 1` in the `InstrumentPrices` constructor). And: "What did you lose by replacing `Duration` with a `double`?" (unit safety - a nanosecond value compiled fine as hours).
- Rejected from AI suggestions, and why: nothing rejected.
- Next: Phase 1 Task 3 - the Kafka producer. Warm-up first: why key `prices` messages by instrument symbol, and what breaks with a null key?

## 2026-12-03 - Kafka topic init container, tick publisher
- Built: Kafka topic init container and a tick publisher sending prices to Kafka.
- Written by me / by the assistant: I wrote all the code. Assistant: explanations and reviews.
- Learned: I learned about handling of Kafka message sending with `KafkaTemplate`. Also, I learned how to store configuration with records! Neat.
- Interview question this answers: "How does Kafka guarantee ordering?" (only per partition - key by the thing that must stay in order; adding partitions changes the key -> partition mapping). Also: "`send()` returned - is the message on the broker?" (no, it's in the producer's buffer; fire-and-log vs blocking `get()` vs outbox, chosen by how bad losing the message is - a price tick is state, a trade is an event). And: "My client reaches the bootstrap server, then fails - why?" (`advertised.listeners`; `localhost` means a different machine in each container).
- Rejected from AI suggestions, and why: nothing rejected this time. My choices: topics are created by infrastructure (init container, auto-create off), not by the app; one tick interval plus a time-speed factor, with `dt` derived from them.
- Next: check that each symbol lands on exactly one partition (300-message check); producer settings (`delivery.timeout.ms` vs `request.timeout.ms`); golden-file test for `PriceTick`; ADR 0004 (topics owned by infrastructure); tune sigma for `time-speed: 60` (CARS moved +5.5% in one tick).

## 2026-12-04 / 2026-12-07 - Golden-file tests for PriceTick, Kafka producer mock interview
- Built: Golden file tests for PriceTick. (`@JsonIgnoreProperties(ignoreUnknown = true)` on `PriceTick`; golden files `price-tick-v1.json`, `-extra-fields`, `-missing-field-price`; read tests with a strict mapper, write test comparing the production serializer's output to the golden file as a JSON tree.) Also a mock interview on the Kafka producer.
- Written by me / by the assistant: I wrote the code and tests; the assistant gave hints and reviews (plus the 12-04 diagnosis of the 1-minute test hang, and 4 new questions in `docs/interview-questions.md`).
- Learned: I learned about the importance of pinning down test configuration to production.
- Interview question this answers: "How do you evolve an event schema without breaking consumers, and how do you test it?" (tolerant reader, golden files in both directions). "How do you know your test can fail?" (remove what it protects - the extra-field test stayed green without the annotation because Spring's mapper already ignores unknown fields). "How do you rename an event field?" (expand-contract; old messages stay in the topic until retention; or rename only in Java with `@JsonProperty`). "Kafka is down for 3 minutes - what happens?" (`send()` buffers and returns; records expire after `delivery.timeout.ms` (120 s) via the callback; `max.block.ms` (60 s) blocks the caller and throws only without metadata or with a full buffer; consumers see a gap, then a burst of stale ticks) - my weak answer in the mock interview, revise it.
- Rejected from AI suggestions, and why: nothing rejected. My choices: annotation on the record, not mapper config, so every Java reader gets it; compare JSON trees, not strings (formatting changes would make it brittle); context-load test hang: start Kafka for now, Testcontainers IT (Task 5) later.
- Next: (1) the 300-message partition check - closes Task 3; (2) Task 4 - a consumer that logs ticks (budget: 2 sessions); (3) warm-up: the producer outage question from the mock interview. Parked as CRs 1-6 in `docs/change-requests.md`. Known issue: `MarketDataApplicationTests` waits ~60 s when Kafka isn't running (also in CI) until Task 5.

## 2026-12-08 - Partition check, TickPublisherTest
- Built: I built TickPublisherTest class checking the sending of the PriceTicks with correct keys and failure monitoring. I also made sure the ticks land in consistent partitions.
- Written by me / by the assistant: I made the majority of the code for tests and completed the CLI check command you provided to finalize the check. You supported the tests with advices on `any()` stubs. (Assistant also added the "one symbol -> one partition" item to Task 5.)
- Learned: I learned how to do some CLI testing in unix easily, then a few interesting lessons about CompletableFuture and how to mock it. Also I learned how and when to mock some things and when it's better to use the real things.
- Interview question this answers: "Who decides which partition a record goes to?" (the producer's partitioner, `murmur2(key) % partitions`; a client with a different hash, a custom partitioner or a null key breaks per-key ordering; partitions can be added, never removed). "Does adding consumers scale?" (only up to the partition count, and only as evenly as the keys spread - here CARS and COMP share partition 0, partition 1 is idle). "How do you know your test can fail?" (manual mutation: pass `null` as the key and see which tests fail, and why - PIT automates it). "Mock or real?" (real `SimpleMeterRegistry` over a mocked `MeterRegistry`; stub broadly with `any()`, verify precisely).
- Rejected from AI suggestions, and why: I decided the tests should be in the code - the assistant suggested only a one-off CLI check for the partition item; I wanted a regression guard (null keys, a changed setup). Also: the assistant claimed an unstubbed `send()` returns `null` and causes a swallowed NPE - my mutation run showed otherwise (Mockito 5 returns a completed `CompletableFuture`).
- Next: (1) Task 4 - a consumer in `portfolio` that logs ticks (budget: 2 sessions); warm-up: `auto.offset.reset` `earliest` vs `latest` for a new vs an existing group; (2) CR-7 (strict stubs) before writing the consumer's tests - answer: which Mockito setting turns an unstubbed call into a loud failure?; (3) CR-5 - ADR 0004 at the end of Phase 1.

## 2026-12-09 - CR-7: TickPublisherTest on strict stubs
- Built: I made a more robust TickPublisherTest with MockitoExtension for strict stubbing.
- Written by me / by the assistant: I wrote all the tests on my own. The assistant guided me with some corrections (plus the throwaway experiment test for the mismatched stub, the IntelliJ import setting, closing CR-7 in the docs).
- Learned: I learned about the strict mode built into MockitoExtension. I learned the useful rule to stub broad, verify precise.
- Interview question this answers: "How can your mocks hide a bug, and how do you make them fail loudly?" (`MockitoExtension` runs each test in a session with `STRICT_STUBS`: an unused stub fails, and a call with other arguments fails - but only while the stub hasn't been used yet; plain `mock()` without the extension has no session and no checks). "Your code catches `Exception` and logs it - what can that hide?" (Mockito's `PotentialStubbingProblem` thrown inside `send()` was caught by `publishTicks()`: test green, counter = 1; in a `@KafkaListener` the same catch means the offset is committed and the message is gone - fine for a tick, not for a trade). Also: "Does an exception in a repeating `@Scheduled` task stop it?" (no, Spring logs it and runs the next tick; the per-tick catch protects the rest of the loop).
- Rejected from AI suggestions, and why: I rejected the idea that the instances created in `@BeforeEach` are shared by all the tests - they're created fresh before each one. (Also: the assistant predicted the old test 1 would fail under strict stubs; the run showed it doesn't, because the stub had already been used.)
- Next: (1) Phase 1 Task 4 - a consumer in `portfolio` that logs ticks (budget: 2 sessions); warm-up: `auto.offset.reset` `earliest` vs `latest` for a new vs an existing group; (2) re-answer the producer-outage question (`delivery.timeout.ms` 120 s vs `max.block.ms` 60 s, what the calling thread does) - still shaky today; (3) CR-5 - ADR 0004 at the end of Phase 1.

## 2026-12-10 - Task 4: tick-logging consumer in portfolio
- Built: I built a simple Kafka logging consumer PoC in the portfolio module reading price ticks. (Experiment 1: consumer down ~62 s -> LAG 250/125/0 per partition, caught up from the committed offset on restart. Experiment 2, first half: two instances in one group got partitions {0, 1} and {2}.)
- Written by me / by the assistant: I wrote all the code myself. Assistant: hints and reviews, added Task 4b (shared `events` module) to `docs/tasks/phase-1.md`.
- Learned: I learned about how to configure `@KafkaListener` in Spring and what information I can receive from its headers.
- Interview question this answers: "`auto.offset.reset` `earliest` vs `latest` - what does it do for a new group vs an existing one?" (only used when there's no valid committed offset: a new group, offsets expired after `offsets.retention.minutes` (7 days), or deleted by retention; an existing group continues from its offset and replays the backlog - the stale burst again). "Why doesn't a consumer block app startup when Kafka is down, but a producer can?" (the listener polls on its own container thread; `send()` blocks the caller for up to `max.block.ms` (60 s) while it has no metadata - the `MarketDataApplicationTests` hang). "Does adding consumers scale?" (2 instances, 3 partitions: a 2/1 split of partitions, and work follows keys, not partitions - partition 1 is idle). Recall: the producer-outage question - answered well this time (ticks from the first minute of a 3-minute outage expire after `delivery.timeout.ms`); still forgot `max.block.ms` without a prompt.
- Rejected from AI suggestions, and why: nothing rejected. My choices: no per-service copies of `PriceTick` (risk of drifting out of sync) - shared `events` module as a separate task (4b); the consumer reads raw `String` for now.
- Next: (1) finish Task 4 experiments - predict, then kill instance 2 with Ctrl+C vs `kill -9` (how long until partition 2 moves? `session.timeout.ms`), then a second group id; (2) Task 4b - shared `events` module, typed `PriceTick` in the listener; (3) Task 5 - Testcontainers IT. Note: `PortfolioApplicationTests` joins the real `portfolio` group on local Kafka - don't run tests while experimenting with running instances (Testcontainers in Task 5 fixes it).

## 2026-12-11 - Task 4: rebalancing, `kill -9` vs graceful shutdown
- Built: We did some experiments with Kafka rebalancing and abrupt vs graceful consumer departure. (Two instances in group `portfolio`: `kill -9` -> partition 2 moved after 48 s, measured twice; Ctrl+C -> about 2.2-2.8 s. No duplicate or skipped offsets in either case: 11493 -> 11494, 13180 -> 13181.)
- Written by me / by the assistant: I ran the commands, some of which the assistant provided. I gave predictions, the assistant provided explanations and tips. No production code changed.
- Learned: I learned about the significance of clean closing of the consumer. I learned about the heartbeat of the consumer.
- Interview question this answers: "A consumer dies with `kill -9` vs a graceful shutdown: how long until its partitions move?" (crash: the broker waits `session.timeout.ms` (45 s) without heartbeats, then the survivor finds out on its next heartbeat (`heartbeat.interval.ms`, 3 s) -> ~48 s; graceful: revoke -> commit -> LeaveGroup, the rebalance starts at once -> ~3 s. Matters for Kubernetes rolling updates: SIGTERM, not SIGKILL.) Also: "Can a crashed consumer cause duplicates?" (yes, when it dies between processing and commit; Spring's container commits after each `poll()` batch (`AckMode.BATCH`, Kafka's `enable.auto.commit` is off), so slower processing or bigger batches widen the window - none seen here at one tick per 0.5 s. Phase 3: idempotent consumer.) Recall: "When is a `static` field safe?" - answered well (`final` fixes the reference, not the object); missed the thread-safety angle.
- Rejected from AI suggestions, and why: nothing.
- Debugging lesson: `./mvnw spring-boot:run` forks the app into a second JVM - `kill -9` on the Maven PID left the app running (LAG stayed 0 for 11 minutes). Ctrl+C signals the whole process group, so both die. Open: the Ctrl+C rebalance showed instance 1 owning only `prices-1`, so a third member (probably an orphaned JVM) may still be in the group.
- Next: (1) finish Task 4 - check the group's members (`--describe --members`, `jps -l`) and kill orphans, then run an instance with a second group id (~10 min); (2) Task 4b - shared `events` module, typed `PriceTick` in the listener; (3) Task 5 - Testcontainers IT.

## 2026-12-14 - Dev environment on a new PC
- Built: Set up env on a new PC. (Temurin JDK 25 as `JAVA_HOME`, first on the system PATH ahead of JDK 17; Docker Engine + Compose inside WSL Ubuntu 24.04; local `.env` from `.env.example`; `./mvnw verify` green on Java 25.0.5.1, `docker compose up` running.)
- Written by me / by the assistant: The assistant wrote the commands, I ran them and set up some config values.
- Learned: Java is backward compatible, not forward; javac can't target newer releases.
- Interview question this answers: "Why can't JDK 23 build a project with `<java.version>25</java.version>`?" (it becomes `javac --release 25`: class file version 69 plus the Java 25 language and API - an older javac only knows releases up to its own; a newer javac can target older ones. At run time the same gap gives `UnsupportedClassVersionError`.) Recall: "Why `.env` gitignored with `.env.example`, and why `:?`?" - answered well (no secrets in git history, per-machine config out of the repo; fail fast instead of half-working - e.g. Postgres applies `POSTGRES_PASSWORD` only when the volume is first created).
- Rejected from AI suggestions, and why: nothing. (The assistant predicted the `*IT` tests would fail without Docker - there are none yet.)
- Next: (1) smoke test on this PC - Compose in WSL, `market-data` + `portfolio` run from Windows, `TickConsumer` logs ticks (if it can't connect: Kafka's advertised listener seen from Windows); (2) finish Task 4 - check the group's members and kill orphans, then a second group id (~10 min); (3) Task 4b - shared `events` module, typed `PriceTick` in the listener.

## 2026-12-15 - Task 4 finished, Task 4b started (DRAFT - Piotr to rewrite in his words)
- Built: smoke test on the new PC (OK, one member in `portfolio`, no orphans). Task 4 last experiment: second group `portfolio-audit` got all 3 partitions without taking any from `portfolio`; started at `latest`; after Ctrl+C + restart resumed exactly at the committed offset (prices-0: last 14441 -> committed 14442; prices-2: 7220 -> 7221), replayed ~46 s of ticks in ~100 ms, all of prices-0 before any of prices-2. Task 4b started: `events` module created, `PriceTick` moved (uncommitted, build not yet green).
- Written by me / by the assistant: (Piotr)
- Learned: (Piotr - in your own words)
- Interview question this answers: "Can producer retries reorder messages in a partition?" (yes with `max.in.flight > 1` and no idempotence; the idempotent producer - producer ID + per-partition sequence numbers - prevents reordering and duplicates from the client's own retries; the ID is per session, so an app re-send (outbox relay crash) is a new record -> the idempotent consumer is needed). "Does Kafka know your message types?" (no - it moves bytes; `__TypeId__` is a Spring serializer header). Recall: retries/ordering question - weak at first (said "Kafka guarantees order"), understood after the walkthrough.
- Rejected from AI suggestions, and why: (Piotr)
- Next: (1) finish Task 4b step 1 (refactor only): `events` deps (`jackson-annotations` compile; `spring-boot-starter-test` test), split `PriceTickTest` (record + golden reads -> `events`; serializer write test stays in `market-data`), golden files shared via test-jar; `./mvnw verify` green, commit. (2) Task 4b step 2: typed listener with `spring.json.add.type.headers=false` (producer), `use.type.headers=false` + `value.default.type` (consumer). (3) Tick Task 4 in `docs/tasks/phase-1.md` and the Phase 1 plan item.

## 2026-12-16 - Task 4b step 1: shared `events` module
- Built: I moved the PriceTick to a separate module events and updated the tests to make them comply. (`PriceTick`, its record tests and the golden files now live in `events`; `market-data` keeps only the serializer write test and reads the golden files through the `events` test-jar. `./mvnw verify` green, committed as `de2f421`.)
- Written by me / by the assistant: I wrote all the changes myself, the assistant provided guidance on how to do it, sometimes after my questions. (Assistant also: the dead-letter item in the Phase 3 plan, CR-11, one new interview question.)
- Learned: I relearned the importance of double-checking that my tests actually test anything. I learned a neat lesson on how to make test resources available for tests in other modules.
- Interview question this answers: "How can a test pass without testing anything?" (Jackson 3 changed `FAIL_ON_UNKNOWN_PROPERTIES` to `false` by default - with a default mapper the extra-fields test stayed green even without `@JsonIgnoreProperties`; I proved it by deleting the annotation. Pin the library default in the test.) "Why does a shared event library depend only on `jackson-annotations`?" (every compile dependency leaks to all services: version clashes, and Spring Boot auto-configures by classpath; test-scope dependencies are not transitive.) "How do you share test fixtures between Maven modules?" (`maven-jar-plugin` `test-jar` goal + a `<type>test-jar</type>`, `test`-scoped dependency; not `src/main/resources`, which would ship in production jars; needs the reactor or `-am`.) Recall: "catch-and-log in a `@KafkaListener`?" - answered well (offset committed, message skipped, OK for ticks with an alert, not for trades); missing piece was what to do instead: Spring Kafka's `DefaultErrorHandler` (seek + backoff, blocking retry stalls all the consumer's partitions) -> recoverer -> dead-letter topic.
- Rejected from AI suggestions, and why: nothing. My decision: the `events` golden-read tests use a plain `JsonMapper`, not Spring Kafka's deserializer - `events` owns the event's representation, not the Kafka one.
- Next: (1) rewrite the Built/Learned/Rejected lines of the 2026-12-15 draft in my words (5 min); then Task 4b step 2 - `portfolio` depends on `events`, typed `PriceTick` listener (`spring.json.add.type.headers=false` on the producer, `use.type.headers=false` + `value.default.type` on the consumer); (2) Task 4b ADR - shared module vs copies vs schema registry; (3) CR-11 - poison-pill tick to `prices-dlt`.

## 2026-12-17 - Task 4b step 2: typed `PriceTick` listener
- Built: I built a typed PriceTick listener in portfolio with a test case for breaking the deserializer config. (`JacksonJsonDeserializer` with `spring.json.value.default.type` + `use.type.headers: false` in `portfolio`, `add.type.headers: false` in `market-data` - new ticks show `NO_HEADERS`. `TickDeserializationTest`: golden file + a bogus `__TypeId__` header -> the expected `PriceTick`; proven to go red with `use.type.headers: true`. Committed as `f557b8f`.)
- Written by me / by the assistant: I wrote all the code, the assistant guided me on what it should look like.
- Learned: I learned how the Kafka type header works, when it breaks things and how to remove it but still keep the application working.
- Interview question this answers: "Why don't you put Java class names in message headers?" (`__TypeId__` couples consumers to the producer's package layout - a refactor like Task 4b breaks them - and only Java/Spring consumers understand it; one topic, one type, the consumer names the type in its own config). "Why didn't Spring complain about my Kafka setting?" (`spring.json.*` under `spring:` is not a Boot property and is silently ignored; Kafka client/serializer settings go under `spring.kafka.consumer.properties` / `producer.properties`). "A record can't be deserialized - what does the consumer do?" (it fails inside `poll()`, before the listener; `DefaultErrorHandler` has no record to retry, so the consumer is stuck on the same offset - seen at `prices-0@27114`, LAG kept growing - fix: `ErrorHandlingDeserializer`, CR-11). Also: "Why trusted packages?" (a header must not be able to make you instantiate any class on the classpath - deserialization gadgets). Recall: `BigDecimal` scale in `equals` / `HashMap` - answered well; `PriceTick` already normalizes the scale in its compact constructor; the trap returns in the order book (`TreeMap` uses `compareTo`, `HashMap` uses `equals`).
- Rejected from AI suggestions, and why: nothing. (The assistant was wrong twice and the runs decided: the stuck record carried the *new* package name, not the old one; a typed constructor plus `configure()` does not throw. My test with the typed constructor stayed green without `default.type`, so it now uses the no-arg constructor like Kafka does. Process change: too many mixed questions per reply made me skip some - now at most one open question per reply.)
- Next: (1) rewrite the 2026-12-15 draft in my words, then the Task 4b ADR (shared module vs copies vs schema registry); (2) CR-11 - poison-pill tick to `prices-dlt` with `ErrorHandlingDeserializer` (tonight's stuck consumer is exactly the case); (3) Task 5 - Testcontainers IT.
