# AI operations flow (planned)

```mermaid
flowchart TD
  Engineer --> ChatAPI[Spring AI ChatClient]
  ChatAPI --> Agent[Question interpretation]
  Agent --> Tools[Read-only diagnostic tools]
  Tools --> Prom[Prometheus metrics]
  Tools --> Kafka[Kafka lag and consumer health]
  Tools --> DB[Database pool and latency metrics]
  Agent --> RAG[Retrieve runbooks]
  RAG --> Vector[(PGVector)]
  Prom --> LLM[LLM synthesis]
  Kafka --> LLM
  DB --> LLM
  Vector --> LLM
  LLM --> Result[Structured diagnosis + evidence + recommendations]
  Result --> Engineer
```

AI is advisory and read-only in the first release. It does not change infrastructure configuration or execute remediation actions.
