# PulseQueue AI

AI-powered high-throughput asynchronous request processing platform.

**Current milestone:** Core order API + Redis idempotency + PostgreSQL transactional outbox + Kafka consumer. AI operations intelligence, advanced observability and Kubernetes are subsequent milestones.

## Prerequisites

- JDK 21
- Maven 3.9+
- Docker Desktop with Docker Compose
- k6 (for load testing)

## Run locally (Windows PowerShell)

```powershell
# 1. Start infrastructure
docker compose -f infrastructure/docker-compose.yml up -d

# 2. Confirm containers are healthy
docker ps

# 3. Build
mvn clean package

# 4. Run
mvn spring-boot:run
```

The API listens on `http://localhost:8080`.

## Submit an order

```powershell
$headers = @{
  "Content-Type" = "application/json"
  "Idempotency-Key" = "demo-order-001"
}
$body = @{
  customerId = "CUSTOMER-1001"
  amount = 2500.00
} | ConvertTo-Json

$response = Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8080/api/v1/orders" `
  -Headers $headers `
  -Body $body

$response
```

The API returns `202 Accepted` with an order ID. The outbox publisher sends the committed event to Kafka, and the consumer processes it asynchronously.

## Check order status

```powershell
Invoke-RestMethod `
  -Method Get `
  -Uri "http://localhost:8080/api/v1/orders/$($response.orderId)"
```

Expected lifecycle: `PENDING` → `PROCESSING` → `COMPLETED`.

## Useful endpoints

- `POST /api/v1/orders` — submit an order (requires `Idempotency-Key` header)
- `GET /api/v1/orders/{id}` — retrieve order status
- `GET /actuator/health` — health
- `GET /actuator/metrics` — Micrometer metrics
- `GET /actuator/prometheus` — Prometheus scrape endpoint

## Load test

Install k6, then run:

```powershell
k6 run load-test/orders.js
```

The script uses an arrival-rate workload. It measures request arrival rate and latency separately from virtual-user concurrency.

## Architecture

```mermaid
flowchart TD
  Client --> API[Spring Boot API]
  API --> Redis[(Redis idempotency)]
  API --> DB[(PostgreSQL orders + outbox)]
  DB --> Relay[Outbox publisher]
  Relay --> Kafka[(Kafka orders topic)]
  Kafka --> Worker[Order consumer]
  Worker --> DB
  API -. metrics .-> Prometheus
  Worker -. metrics .-> Prometheus
  Prometheus --> Grafana
  Prometheus --> AI[Spring AI operations service]
  AI --> LLM[LLM]
  AI --> Vector[(PGVector knowledge base)]
```

## Important engineering notes

1. The outbox publisher is deliberately at-least-once. A crash after Kafka acknowledges a message but before `published_at` is committed can cause republishing. Consumers must be idempotent.
2. The starter consumer demonstrates status transitions; it is not a complete payment or inventory workflow.
3. Redis idempotency is a fast first guard. For production-grade guarantees, add a durable idempotency table with a unique constraint and request-payload hash in PostgreSQL. Handle concurrent duplicate requests and mismatched payloads explicitly.
4. The local Kafka setup is a single broker and is not highly available.
5. Do not expose Actuator details publicly in production.
6. The load-test script generates traffic; performance claims must come from recorded benchmark results on a documented machine and configuration.

## Roadmap

- [x] API + order persistence
- [x] Redis idempotency starter
- [x] Transactional outbox starter
- [x] Kafka producer/consumer flow
- [ ] Durable idempotency table and payload mismatch handling
- [ ] Kafka retry and dead-letter topic
- [ ] Testcontainers integration tests
- [ ] Prometheus + Grafana dashboards
- [ ] OpenTelemetry tracing
- [ ] Spring AI ChatClient and operational tool calling
- [ ] RAG + PGVector
- [ ] Docker image and Kubernetes deployment
- [ ] Reproducible benchmark report

## Copyright & Usage

© 2026 Rugveda Deshpande and Chinmay Paranjape. All rights reserved.

PulseQueue is a collaborative software engineering project developed for learning, experimentation, and portfolio demonstration.

The source code, architecture, documentation, and project materials are protected by copyright.

No permission is granted to reproduce, redistribute, modify, or commercially use this project or substantial portions of its contents without prior written consent from the copyright holders.

Viewing the repository for educational and evaluation purposes does not grant permission to reuse or redistribute its contents.

For permission or collaboration enquiries, please contact the project contributors.
