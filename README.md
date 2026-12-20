# E-Banking Money Account Transactions Microservice

**CI/CD Pipeline (CircleCI):** [https://app.circleci.com/pipelines/github/Samin-15/ebanking-transaction-service](https://app.circleci.com/pipelines/github/Samin-15/ebanking-transaction-service)

A cloud-native Java / Spring Boot microservice that consumes multi-currency money account transactions from Apache Kafka, persists them into PostgreSQL, and exposes a JWT-secured, paginated REST API returning monthly transactions alongside live converted credit and debit page totals.

---

## 1. System Architecture (C4 Context & Container View)

```mermaid
flowchart LR
    User["E-Banking Customer\n(Web / Mobile Portal)"]
    Kafka[("Apache Kafka\nTopic: bank-transactions")]
    Service["Transaction Microservice\n(Java 21 / Spring Boot 4)"]
    DB[("PostgreSQL 16\nIndexed Transaction Store")]
    FX["External FX Provider\n(api.frankfurter.dev)"]

    Kafka -->|"1. Consumes JSON events"| Service
    Service -->|"2. Idempotent upsert"| DB
    User -->|"3. GET /api/v1/transactions\n(Bearer JWT)"| Service
    Service -->|"4. Paginated query\n(customer_id + month)"| DB
    Service -->|"5. Cached FX lookup"| FX
```

---

## 2. Database Schema & Evolution (ER Diagram)

Schema evolution is managed via **Flyway** (`src/main/resources/db/migration/`). Because raw Kafka events identify accounts by IBAN rather than internal customer ID, `account_owners` resolves each IBAN to its owning customer during ingestion.

```mermaid
erDiagram
    ACCOUNT_OWNERS ||--o{ TRANSACTIONS : "maps IBAN to customer"
    ACCOUNT_OWNERS {
        varchar(34) iban PK
        varchar(50) customer_id
    }
    TRANSACTIONS {
        varchar(64) id PK
        varchar(50) customer_id
        varchar(34) iban
        numeric(19_4) amount
        varchar(3) currency
        date value_date
        text description
    }
```

---

## 3. Key Architectural Decisions & Scale Strategy

* **CQRS-Style Decoupling (Kafka -> PostgreSQL):** With ~100,000 customers generating ~2,000 transactions/month over 10 years (~24B records), querying Kafka directly is infeasible. An asynchronous `@KafkaListener` ingests events continuously into PostgreSQL, isolating read traffic from ingestion spikes.
* **Indexing & Production Partitioning:** A composite B-Tree index `(customer_id, value_date DESC)` enables millisecond slice lookups per user/month. In production at multi-billion row volume, `transactions` would be declaratively range-partitioned by `value_date` (monthly/yearly partitions) with cold partitions archived to object storage.
* **Exact Monetary Precision:** All amounts are stored as `NUMERIC(19, 4)` in SQL and `BigDecimal` in Java to eliminate IEEE-754 floating-point rounding drift. Trailing-minus debit strings (e.g., `GBP 100-`) are normalized to signed decimals at ingestion.
* **Page-Scoped FX Conversion & Caching:** Exchange rates are fetched only for currencies appearing on the requested page and cached in memory via **Caffeine** (`expireAfterWrite=1h`), cutting external HTTP calls by >99% under load. (In a multi-replica Kubernetes cluster, this local cache can be swapped for a shared Redis cache via Spring Cache).
* **Zero-Trust Authorization (IDOR Prevention):** The endpoint extracts `customerId` strictly from the verified JWT `sub` claim rather than a URL/query parameter, ensuring authenticated clients can never access another customer's ledger.

---

## 4. Project Structure

```text
├── .circleci/config.yml          # Automated CI pipeline running unit & Testcontainers tests
├── k8s/                          # Kubernetes / OpenShift manifests (Deployment, Service, ConfigMap, Secret)
├── docker-compose.yaml           # Local PostgreSQL 16 & Apache Kafka (KRaft) stack
├── Dockerfile                    # Multi-stage production container build (non-root JRE 21)
└── src/
    ├── main/
    │   ├── java/com/ebanking/transactions/
    │   │   ├── config/           # Spring Security (JWT), Caffeine Cache, and OpenAPI config
    │   │   ├── consumer/         # Idempotent Kafka listener & amount/currency parser
    │   │   ├── controller/       # REST API endpoint (/api/v1/transactions)
    │   │   ├── dto/              # Immutable request/response records
    │   │   ├── entity/           # JPA entities
    │   │   ├── exception/        # RFC 7807 ProblemDetail global exception handler
    │   │   ├── repository/       # Spring Data JPA repositories
    │   │   └── service/          # Paginated query orchestration & cached FX conversion
    │   └── resources/
    │       ├── application.yaml  # Service, Kafka, Cache, and Actuator configuration
    │       └── db/migration/     # Flyway SQL versioned migrations
    └── test/                     # Unit, MockMvc API contract, and Testcontainers integration tests
```

---

## 5. Running & Testing Locally

### Prerequisites
* Java 21, Docker Desktop, Maven Wrapper (`./mvnw` or `.\mvnw.cmd`)

### 1. Start Infrastructure & Application
```bash
docker compose up -d
./mvnw spring-boot:run
```

### 2. Explore Interactive API Docs & Health Probes
* **Swagger UI:** `http://localhost:8080/swagger-ui.html`
* **Health Check:** `http://localhost:8080/actuator/health`

### 3. Run Automated Test Suite (Unit + Testcontainers)
```bash
./mvnw test
```
