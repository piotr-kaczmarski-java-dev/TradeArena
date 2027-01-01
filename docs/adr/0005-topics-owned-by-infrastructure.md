# 0005 - Kafka topics are owned by infrastructure

- **Status:** Accepted
- **Date:** 2026-12-25 (decided and implemented 2026-12-03)

## Context
Something has to create the Kafka topics (`prices`, `prices-dlt`, later `orders`, `trades`, `trade-settled`) with the right number of partitions before the services use them.

The partition count matters:
- Within a consumer group, one partition is read by one instance. With 1 partition and 3 `portfolio` instances, one works and two are idle.
- Raising the count later changes `hash(key) % number of partitions`, so `CARS` can move to another partition. Kafka guarantees order only within a partition, so the order of `CARS` messages is not guaranteed around the change.

## Decision
Infrastructure creates the topics, not the services. Locally this is the `kafka-init` container in `compose.yaml`, which runs once Kafka is healthy. Broker auto-create is off.

## Alternatives considered
- **Broker auto-create** - a mistyped name silently creates a new topic (`prlces`): the producer writes to it, `portfolio` gets nothing, and nobody knows until monitoring fires an alert, if there is one. Topics also get the broker's default partition count (1 unless configured) instead of one we chose.
- **`NewTopic` beans in Spring** - perfectly valid, but it makes the application responsible for infrastructure. My main reason is separation of concerns. It is also a separation in time: a bean runs only when a service starts, while `kafka-init` runs right after Kafka, before the services.

## Consequences
- Easier: names and partition counts are in one place, and services can expect the topics to exist when they start.
- Harder: a new topic needs an infrastructure change as well as a code change. Forgetting it hurts: on 2026-12-18 `prices-dlt` was missing, and the consumer got stuck retrying the same record. Integration tests don't use `compose.yaml`, so they create their own topics and can drift from it.
- Watch for: `--if-not-exists` leaves an existing topic as it is, even if its partition count is wrong. The services are not in Compose yet, so nothing enforces "topics first, then services"; that has to be set up when they are, and again in Kubernetes.
- Revisit when Kafka moves to Kubernetes and `kafka-init` needs a replacement there.
