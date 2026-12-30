# Architecture Decision Records

## ADR-001: Kafka for asynchronous processing
**Status:** Accepted  
**Decision:** Use Kafka to decouple request acceptance from order processing.  
**Consequences:** Eventual consistency, consumer lag monitoring, retry and duplicate-delivery handling are required.

## ADR-002: PostgreSQL as source of truth
**Status:** Accepted  
**Decision:** Persist order state and outbox events in PostgreSQL.  
**Consequences:** ACID transactions and durable state; database capacity must be measured and controlled.

## ADR-003: Redis for fast idempotency lookup
**Status:** Accepted for first milestone  
**Decision:** Use Redis SET-if-absent with TTL to claim idempotency keys.  
**Consequences:** Redis is not the ultimate durability boundary. Add a database unique constraint and request hash before production use.

## ADR-004: Transactional Outbox
**Status:** Accepted  
**Decision:** Write order and event record in the same database transaction; publish outbox records asynchronously.  
**Consequences:** At-least-once publication; consumers must be idempotent. Multiple publisher instances will require row claiming/locking (for example SKIP LOCKED).

## ADR-005: Virtual threads
**Status:** Accepted for evaluation  
**Decision:** Enable Java 21 virtual threads and benchmark against platform threads.  
**Consequences:** Virtual threads do not increase database connection capacity or remove the need for backpressure.

## ADR-006: Spring AI for operations intelligence
**Status:** Planned  
**Decision:** Use Spring AI for natural-language diagnostics, tool calling and RAG.  
**Consequences:** LLM calls are isolated from the order path; outputs are advisory and grounded in retrieved telemetry.

## ADR-007: Observability
**Status:** Accepted  
**Decision:** Use Micrometer/Prometheus, Grafana and OpenTelemetry.  
**Consequences:** Instrumentation and metric cardinality must be controlled.

## ADR-008: Separate AI from order critical path
**Status:** Accepted  
**Decision:** AI is a separate operational subsystem.  
**Consequences:** AI outages do not prevent order submission or processing.
