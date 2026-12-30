# Request flow

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant A as Spring API
  participant R as Redis
  participant P as PostgreSQL
  participant O as Outbox Publisher
  participant K as Kafka
  participant W as Worker

  C->>A: POST /api/v1/orders + Idempotency-Key
  A->>A: Validate request
  A->>R: SET key if absent
  alt Duplicate
    R-->>A: Existing order ID
    A-->>C: Existing order response
  else New request
    R-->>A: Key claimed
    A->>P: Transaction: insert order + outbox event
    P-->>A: Commit
    A-->>C: 202 Accepted + order ID
    O->>P: Poll unpublished outbox
    O->>K: Publish event
    K-->>O: Acknowledgement
    O->>P: Mark published
    K->>W: Deliver event
    W->>P: Update order status
  end
  C->>A: GET /api/v1/orders/{id}
  A->>P: Read status
  P-->>A: Order status
  A-->>C: Response
```

The outbox publisher is at-least-once. Duplicate Kafka delivery is expected and must be handled idempotently by consumers.
