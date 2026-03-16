# KYC Agent + Transaction Monitoring Agent (Local, Ollama, RAG, Shared H2)

This repository contains two Spring Boot services that share a single persistent H2 database file:

- **KYC Agent** (port **8081**) — generates a KYC decision using **Spring AI + Ollama** and a **SimpleVectorStore** (RAG). Persists the resulting risk profile.
- **Transaction Monitoring Agent** (port **8082**) — reads the persisted risk profile and produces a transaction decision. Persists transaction events and decisions.

Both agents can be started together using the root script:
- [start_agents.bat](file:///c:/Users/Suresh%20M/Documents/trae_projects/KYC_Agent/start_agents.bat)

---

## Architecture (High-level)

### Components
- **Ollama**: local model runtime
  - Chat model: `llama3.2:latest`
  - Embeddings model: `nomic-embed-text:latest`
- **KYC Agent**: REST API + AI logic + RAG policies + persistence
- **Transaction Monitor Agent**: REST API + rules engine + persistence
- **Shared H2 DB**: one file used by both services

### Shared database (H2 file)
Both apps use the same JDBC URL pattern:

`jdbc:h2:file:${KYC_SHARED_DB_PATH:../kyc_shared_db};AUTO_SERVER=TRUE;MODE=PostgreSQL`

With the provided startup script, the shared DB path is:

`C:\Users\Suresh M\Documents\trae_projects\KYC_Agent\kyc_shared_db`

H2 will create files like:
- `kyc_shared_db.mv.db`

---

## Endpoints

### KYC Agent (8081)
- `POST http://localhost:8081/api/kyc/process`
- `GET  http://localhost:8081/actuator/health`
- `GET  http://localhost:8081/h2-console`

### Transaction Monitoring Agent (8082)
- `POST http://localhost:8082/api/tx/process`
- `GET  http://localhost:8082/actuator/health`
- `GET  http://localhost:8082/h2-console`

---

## How KYC Agent works (RAG + AI)

Code reference:
- KYC logic: [KycService.java](file:///c:/Users/Suresh%20M/Documents/trae_projects/KYC_Agent/KYC-agent/src/main/java/com/kycagent/service/KycService.java)

Flow:
1. Request arrives at controller.
2. KYC Agent builds a strict prompt and calls Ollama via Spring AI `ChatClient`.
3. RAG: a small set of policy documents are stored in `SimpleVectorStore`.
4. Response is cleaned to extract JSON only and then mapped into `KycResponse`.
5. Persist:
   - `customer_risk_profile` (latest profile per customer)
   - `kyc_decision_event` (audit history)

Persistence entities:
- [CustomerRiskProfile.java](file:///c:/Users/Suresh%20M/Documents/trae_projects/KYC_Agent/KYC-agent/src/main/java/com/kycagent/persistence/CustomerRiskProfile.java)
- [KycDecisionEvent.java](file:///c:/Users/Suresh%20M/Documents/trae_projects/KYC_Agent/KYC-agent/src/main/java/com/kycagent/persistence/KycDecisionEvent.java)

---

## How Transaction Monitoring Agent works (uses persisted KYC output)

Code reference:
- TM logic: [TransactionMonitoringService.java](file:///c:/Users/Suresh%20M/Documents/trae_projects/KYC_Agent/Transaction-monitor-agent/src/main/java/com/txmonitor/service/TransactionMonitoringService.java)

Flow:
1. Transaction request arrives.
2. Agent loads `customer_risk_profile` for the given `customerId`.
3. Computes `transactionRiskScore` using simple rules (amount/channel/risk tier).
4. Computes final decision:
   - `finalRiskScore >= 80` → `BLOCK`
   - `finalRiskScore >= 50` → `REVIEW`
   - else → `APPROVE`
5. Persists:
   - `transaction_event`
   - `transaction_decision`

---

## Sequence diagram (end-to-end)

```mermaid
sequenceDiagram
    participant U as User
    participant K as KYC Agent (8081)
    participant O as Ollama (11434)
    participant DB as Shared H2 DB (file)
    participant T as Tx Monitor Agent (8082)

    U->>K: POST /api/kyc/process (KycRequest)
    K->>O: Chat completion (llama3.2) + embeddings (nomic-embed-text)
    O-->>K: JSON KycResponse
    K->>DB: Upsert customer_risk_profile
    K->>DB: Insert kyc_decision_event
    K-->>U: KycResponse

    U->>T: POST /api/tx/process (TransactionRequest)
    T->>DB: Read customer_risk_profile(customerId)
    T->>DB: Insert transaction_event
    T->>DB: Insert transaction_decision
    T-->>U: TransactionResponse
```

---

## Manual run (recommended)

### 1) Start everything (Ollama + both agents)
From repo root:

```bat
.\start_agents.bat
```

### 2) Test KYC API (writes risk profile)
Use `documentNumber` as the customer key (example `A1234567`).

```powershell
Invoke-RestMethod -Uri "http://localhost:8081/api/kyc/process" -Method Post -ContentType "application/json" -Body '{
  "name": "Test User",
  "dob": "1990-01-01",
  "address": "123 Simulation Lane, Test City, TS 12345",
  "documentType": "Passport",
  "documentNumber": "A1234567",
  "country": "USA"
}'
```

### 3) Test Transaction API (reads risk profile)

```powershell
Invoke-RestMethod -Uri "http://localhost:8082/api/tx/process" -Method Post -ContentType "application/json" -Body '{
  "transactionId": "tx-1",
  "customerId": "A1234567",
  "amount": 12000.00,
  "currency": "USD",
  "merchant": "Test Merchant",
  "channel": "CARD"
}'
```

---

## H2 Console (view database)

Open in browser:
- KYC Agent console: `http://localhost:8081/h2-console`
- Tx Agent console: `http://localhost:8082/h2-console`

Use these settings:
- **Driver Class**: `org.h2.Driver`
- **JDBC URL** (recommended to use absolute path):
  - `jdbc:h2:file:C:/Users/Suresh%20M/Documents/trae_projects/KYC_Agent/kyc_shared_db;AUTO_SERVER=TRUE;MODE=PostgreSQL`
- **User Name**: `sa`
- **Password**: (empty)

Useful tables:
- `CUSTOMER_RISK_PROFILE`
- `KYC_DECISION_EVENT`
- `TRANSACTION_EVENT`
- `TRANSACTION_DECISION`

---

## Moving to Postgres later (migration plan)

The fastest path to “production style” is to keep the entity model and repository layer the same, and change only configuration:

1. Replace H2 dependency with Postgres driver.
2. Update datasource properties:
   - `spring.datasource.url=jdbc:postgresql://...`
   - `spring.datasource.username=...`
   - `spring.datasource.password=...`
3. Switch JSON columns from `TEXT` to `jsonb` (optional optimization).
4. Add indexes (customer_id, created_at, txn_id).

