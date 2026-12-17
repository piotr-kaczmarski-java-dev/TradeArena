# Interview questions

Collected while building. Mark ✅ when you can answer out loud in under two minutes without notes.

## Kafka
- [ ] How do partitions and keys affect ordering? Why key by instrument?
- [ ] What happens if a consumer crashes after processing but before committing the offset?
- [ ] At-most-once, at-least-once, exactly-once - which do you get by default, and what does "exactly-once" really cover?
- [ ] What is the dual-write problem, and how does the outbox pattern solve it?
- [ ] How do you make a consumer idempotent?
- [ ] What's a dead-letter topic and when do you use one?
- [ ] `send()` returned - is the message on the broker? Fire-and-log vs blocking `get()` vs outbox: how do you choose?
- [ ] The broker is down for 3 minutes - what happens to the thread calling `send()`, to the buffered messages, and what do consumers see when it's back? (`delivery.timeout.ms`, `max.block.ms`, stale burst)
- [ ] Can retries reorder messages within one partition? How does the idempotent producer prevent it?
- [ ] How do you rename a field in an event schema without breaking independently deployed consumers? (expand-contract, retention, or rename only in code)
- [ ] Your `@KafkaListener` wraps its body in `try { ... } catch (Exception e) { log }` and processing fails. What happens to the offset and the message - and when is that acceptable?
- [ ] `auto.offset.reset` `earliest` vs `latest`: what does each do for a new group, and for an existing one? When does a long-running group hit the reset again?
- [ ] Kafka is down when the app starts: why does a `@KafkaListener` app still start, while a producer's `send()` can block for 60 s?
- [ ] You add a second consumer instance to the group. How are 3 partitions split, and why can the work still be uneven? What does a fourth instance do?
- [ ] A consumer dies with `kill -9` vs a graceful shutdown: how long until its partitions move, and why? (`session.timeout.ms`, leave-group)
- [ ] Who commits the offset in Spring Kafka - Kafka's auto-commit or the listener container? When exactly, with the default `AckMode.BATCH`, and what does that mean for duplicates after a crash?
- [ ] Who retries a failed record in Spring Kafka, and how (`DefaultErrorHandler`, seek + backoff, recoverer)? Blocking vs non-blocking retry (`@RetryableTopic`): what does each cost? Why is a deserialization error not retried?
- [ ] Shared event library vs per-service copies vs schema registry: which would you pick, in a monorepo and in a 20-team company?
- [ ] Spring Kafka's `__TypeId__` header: what is it for, why turn it off, and how does the consumer then know the type? Why do trusted packages exist?
- [ ] A record can't be deserialized: where does it fail, why can't `DefaultErrorHandler` retry it, and what do you see in `LAG`? (`ErrorHandlingDeserializer`)

## Matching engine / core Java
- [ ] Which data structures for an order book, and what's the complexity of insert, cancel and match?
- [ ] Explain price-time priority.
- [ ] Why a single writer per instrument instead of locks? What are the trade-offs?
- [ ] Virtual threads: what problem do they solve, and when do they not help?
- [ ] How do you benchmark Java code without fooling yourself? (JIT warm-up, dead-code elimination - JMH)
- [ ] Is Java backward or forward compatible? Why can't JDK 23 compile with `--release 25`, and what error does a Java 25 jar give on a Java 17 JVM?

## Persistence
- [ ] Optimistic vs pessimistic locking - which for a cash balance, and why?
- [ ] What's the N+1 problem? How do you detect and fix it?
- [ ] Where do transaction boundaries belong, and what does `@Transactional` propagation do?
- [ ] Why Flyway instead of `ddl-auto`?

## Testing
- [ ] Unit vs integration tests - what goes where in this project?
- [ ] Why Testcontainers rather than H2 or an embedded Kafka?
- [ ] How do you test concurrent code?
- [ ] How can mocks hide a bug? What does Mockito's strict stubbing catch, and what does it not catch?

## Docker / Kubernetes / CI
- [ ] Readiness vs liveness probes?
- [ ] How does a rolling update avoid downtime?
- [ ] ConfigMap vs Secret - and why a Kubernetes Secret is not really secret?
- [ ] Describe your CI pipeline stage by stage.
- [ ] How do you keep secrets out of the repo in local Compose setups, and why fail fast (`${VAR:?}`) instead of defaults?

## System design
- [ ] Walk me through TradeArena's architecture in 5 minutes.
- [ ] What happens when the portfolio service is down for 10 minutes?
- [ ] How would you scale the matching engine to 1000 instruments?
- [ ] How do you prevent a player from spending the same cash twice?

## AI tools
- [ ] How do you use AI coding tools, and how do you keep quality under control?
- [ ] Give an example of an AI suggestion you rejected, and why.
