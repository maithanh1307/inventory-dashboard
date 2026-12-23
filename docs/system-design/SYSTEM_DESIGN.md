# System Design Document: Intelligent Inventory Dashboard (Scenario B)

## 1. Purpose and scope

Dealerships lose money on vehicles that sit unsold (financing cost, depreciation, lot space). The **Intelligent Inventory Dashboard**
gives a dealership manager a live view of vehicle stock, highlights **aging stock** (in inventory for more than 90 days) and lets the manager
**record what is being done** about each aging vehicle.

Requirements from the assessment (Scenario B):

1. **Inventory visualization**: a filterable list of a dealership's vehicles (make, model, age).
2. **Aging stock identification**: automatically find and prominently show vehicles older than 90 days.
3. **Actionable insights**: log and persist a status or proposed action for each aging vehicle.

**Chosen layer: backend.** A REST API with a persistent MySQL database. The client is stubbed with Swagger UI/OpenAPI, cURL and a Postman collection
(allowed by the assessment). Every ambiguity and its resolution is listed in `docs/analysis/assumptions-and-decisions.md`.

## 2. Architecture

A **layered modular monolith**: one deployable Spring Boot service, packaged by feature, with clear boundaries so a module could later become a service.
It is **stateless**, so it scales horizontally behind a load balancer; all state is in MySQL.

```mermaid
flowchart LR
  Client["Client stub<br/>Swagger UI / cURL / Postman"] -->|HTTP + JSON| Filters

  subgraph App["Spring Boot application (stateless)"]
    Filters["Servlet filters<br/>CorrelationIdFilter, RequestLoggingFilter"] --> Auth["RoleAuthInterceptor<br/>(@RequiresRole)"]
    Auth --> Controllers["Controllers<br/>(HTTP mapping only)"]
    Controllers --> Services["Services<br/>(business rules, transactions)"]
    Services --> Policy["AgingPolicy + Clock<br/>(the 90-day rule)"]
    Services --> Repos["Repositories<br/>Spring Data JPA + Specifications"]
    Services --> Metrics["InventoryMetrics<br/>(Micrometer)"]
    Controllers -.errors.-> Advice["GlobalExceptionHandler<br/>(RFC 7807 problem details)"]
  end

  Repos -->|JDBC, HikariCP pool| DB[("MySQL 8.4<br/>InnoDB, utf8mb4")]
  Flyway["Flyway migrations<br/>(schema + demo data)"] --> DB
  Metrics -->|/actuator/prometheus| Prom["Prometheus (optional)"] --> Grafana["Grafana (optional)"]
```

### Deployment

```mermaid
flowchart LR
  subgraph Compose["docker compose"]
    App["app container<br/>JRE 21, non-root, healthcheck"] -->|"service name: mysql"| MySQL["mysql container<br/>volume: mysql_data"]
  end
  User["Browser / curl"] -->|":8080"| App
  Prom["prometheus (optional)"] -.scrape.-> App
```

## 3. Components

| Component | Package | Role |
|-----------|---------|------|
| Controllers | `*.controller` | Map HTTP to service calls. No business logic. |
| Services | `*.service` | Business rules, transactions, orchestration. |
| `AgingPolicy` | `aging.service` | The **only** place that knows the aging rule. Age = days from stock-in date to today **at the dealership**; aging = age > threshold. Also exposes the same rule as a cutoff date for SQL. |
| Specifications | `inventory.repository` | Build the dynamic `WHERE` clause from the filters. |
| Repositories | `*.repository` | Data access (Spring Data JPA, a few JPQL/native queries for aggregates). |
| Entities | `*.entity` | `Dealership`, `Vehicle`, `AgingAction`. IDs instead of associations (see 8). |
| DTOs and mappers | `*.dto`, `*.mapper` | The API shape. Entities are never exposed. |
| `GlobalExceptionHandler` | `common.exception` | One error format for every failure, with a correlation id; never leaks internals. |
| `RoleAuthInterceptor` | `common.security` | Header-based role check for write endpoints (stub for real authentication). |
| Filters | `common.logging` | Correlation id per request; one log line per request. |
| `InventoryMetrics` | `common.metrics` | Business metrics for Prometheus. |
| Flyway | `db/migration` | Versioned schema (V1-V4) and demo data (V5). Hibernate only validates. |

## 4. Data flow

### Reading the inventory (filter, aging view, list)

```mermaid
sequenceDiagram
  participant C as Client
  participant Ctl as InventoryController
  participant S as InventoryService
  participant P as AgingPolicy
  participant R as VehicleRepository
  participant A as AgingActionService
  participant DB as MySQL

  C->>Ctl: GET /dealerships/1/vehicles?aging=true&make=toyota
  Ctl->>S: list(filter, page, size, sort)
  S->>DB: load dealership (404 if unknown)
  S->>P: today at the dealership, aging cutoff date
  S->>R: findAll(specification, pageable)
  R->>DB: SELECT ... WHERE dealership, status, stock_in_date < cutoff, make = ? ORDER BY ... LIMIT
  S->>A: findCurrentActions(ids of this page)
  A->>DB: ONE query for all vehicles on the page
  S->>P: evaluate(age, aging flag) per vehicle
  S-->>Ctl: page of VehicleResponse
  Ctl-->>C: 200 JSON (age, aging, currentAction per row)
```

### Logging an action

```mermaid
sequenceDiagram
  participant C as Client
  participant I as RoleAuthInterceptor
  participant Ctl as AgingActionController
  participant S as AgingActionService
  participant DB as MySQL

  C->>I: POST .../actions (X-User-Name, X-User-Role)
  I-->>C: 401 no identity / 403 not a MANAGER
  I->>Ctl: identified manager
  Ctl->>Ctl: validate body (@Valid)
  Ctl->>S: logAction(..., loggedBy)
  Note over S,DB: ONE transaction
  S->>DB: load vehicle with OPTIMISTIC lock
  S->>S: sold? 409. aging? else 422
  S->>DB: INSERT aging_action
  S->>DB: COMMIT, version check (409 if the vehicle changed meanwhile)
  S-->>C: 201 (counter incremented after the commit)
```

## 5. Data model

```mermaid
erDiagram
  DEALERSHIP ||--o{ VEHICLE : stocks
  VEHICLE ||--o{ AGING_ACTION : "has history"

  DEALERSHIP {
    bigint id PK
    varchar name
    varchar timezone
    datetime created_at
  }
  VEHICLE {
    bigint id PK
    bigint dealership_id FK
    varchar vin UK
    varchar make
    varchar model
    int model_year
    varchar trim_level
    varchar colour
    decimal price
    varchar currency
    date stock_in_date
    varchar status
    int version
    datetime created_at
    datetime updated_at
  }
  AGING_ACTION {
    bigint id PK
    bigint vehicle_id FK
    varchar action_type
    varchar note
    varchar logged_by
    datetime created_at
  }
```

| Index | Query it serves |
|-------|-----------------|
| `vehicle (dealership_id, status, stock_in_date)` | Inventory and aging lists, age filters, KPI counts |
| `vehicle (dealership_id, make, model)` | Make and model filters, filter dropdowns |
| `aging_action (vehicle_id, created_at DESC, id DESC)` | Action history and current action |
| `vehicle (vin)` unique | No duplicate VINs |

Integrity is enforced in the database too: foreign keys, `NOT NULL`, `CHECK` constraints on status, action type, price and VIN length.

## 6. API

Base path `/api/v1`. Full contract: Swagger UI at `/swagger-ui.html`, spec at `/v3/api-docs`.

| Method and path | Purpose |
|-----------------|---------|
| `GET /dealerships` | List dealerships |
| `GET /dealerships/{d}/vehicles` | Filterable, sortable, paginated inventory |
| `GET /dealerships/{d}/vehicles/aging` | Aging stock, oldest first |
| `GET /dealerships/{d}/vehicles/{id}` | One vehicle with its history |
| `POST /dealerships/{d}/vehicles/{id}/actions` | Log an action (MANAGER only) |
| `GET /dealerships/{d}/vehicles/{id}/actions` | Action history, newest first |
| `GET /dealerships/{d}/inventory/summary` | KPIs |
| `GET /dealerships/{d}/inventory/filters` | Makes and models for dropdowns |

Errors use RFC 7807 JSON with `status`, `title`, `detail`, a stable `errorCode` and a `correlationId`.
Statuses: 400 invalid input or filter, 401/403 identity or role, 404 not found (also another dealership's data), 409 conflict, 422 business rule, 503 database unavailable.

## 7. Technology choices

| Choice | Why |
|--------|-----|
| **Java 21, Spring Boot 4.2** | Requested stack. LTS Java, mature ecosystem; Actuator, validation, JPA and test support come with the framework. |
| **MySQL 8.4** | Requested database. Relational model fits the data; supports CHECK constraints, descending indexes, window functions. |
| **Spring Data JPA + Specifications** | Dynamic filters without hand-built SQL strings; parameters are always bound (no SQL injection). |
| **Flyway** | Versioned, repeatable schema. Hibernate `ddl-auto=validate` only checks it. Demo data is a migration. |
| **springdoc-openapi** | Generates the API contract from the code, so docs cannot drift. |
| **Micrometer + Prometheus registry** | Standard metrics with Spring Boot; no custom code for HTTP and JVM metrics. |
| **Spring Boot structured logging** | JSON logs with no extra library. |
| **JUnit 5, Mockito, AssertJ** | Fast unit tests. |
| **Testcontainers (MySQL)** | Integration tests on the real database engine, so collation, constraints and SQL behave as in production. |
| **JaCoCo** | Coverage report and a quality gate on the service layer. |
| **Docker, Docker Compose** | One command starts the database and the app; multi-stage image, non-root user, health checks. |

Deliberately not used: Spring Security (a small interceptor suffices for the stub), MapStruct (few simple mappings), caching (computed on request is the requirement, and indexes keep it fast), message queues, microservices.

## 8. Key design decisions and trade-offs

| Decision | Reason | Trade-off |
|----------|--------|-----------|
| **Age is derived, never stored** | It can never be stale and needs no nightly job (FR "real-time"). | Computed per request; kept cheap with indexes. |
| **Age filters become date ranges** | `stock_in_date < cutoff` uses the index; `DATEDIFF(...)` would not. | The same rule exists as Java and as a cutoff date; a test proves they agree for ages 0 to 200. |
| **"Today" uses the dealership's time zone** | A vehicle can be 90 days old in London and 91 in Vietnam; managers expect their local day. | Needs a valid time zone per dealership. |
| **Append-only action history** | Keeps the full audit trail; the latest entry is the current status. | Needs a "latest per vehicle" query (solved with one batched query). |
| **Plain ids instead of JPA associations** | Every query is scoped by id; no lazy loading, no hidden N+1; modules stay independent. | No navigation between entities; joins are written explicitly. |
| **Optimistic locking on the vehicle** | A vehicle sold while a manager logs an action gives a clean 409 instead of acting on stale data. | The caller must retry. |
| **One `AgingPolicy`** | A rule that lives in one class cannot disagree with itself. | None significant. |
| **Header-based role check (stub)** | Satisfies "a manager logs actions" without building an identity system; replaceable behind `@RequiresRole`. | **Not secure on its own**: anyone can send the headers. Only acceptable behind a trusted gateway. |
| **Native SQL for the average age** | Date arithmetic is cleanest in MySQL. | MySQL-specific (the stack is fixed to MySQL). |
| **Current action by highest id in the KPI query** | Cheap correlated subquery; ids only grow in an append-only table. | Could differ from the "created_at, id" ordering only if two entries for one vehicle were saved within the same instant out of order. |

## 9. Observability strategy

| Pillar | What is implemented |
|--------|---------------------|
| **Logging** | Every request has a correlation id (`X-Correlation-Id`, taken from the caller if safe, generated otherwise) in the logging context, the response header and error bodies. One INFO line per request (method, path, status, duration). Business events log ids and types only, never free-text notes. Console shows `[id]` locally; the `docker` profile writes structured JSON. |
| **Metrics** | HTTP latency and JVM metrics (automatic), connection pool, plus `inventory_actions_logged_total{actionType}` and `inventory_aging_vehicles`. Exposed at `/actuator/prometheus`; optional Prometheus and Grafana containers. |
| **Health** | `/actuator/health` (includes the database), liveness and readiness probes (used by the Docker healthcheck). |
| **Tracing** | Correlation id across logs and responses. Distributed tracing (OpenTelemetry) is not needed for a single service; adding it later means one dependency plus the Micrometer tracing bridge. |

## 10. Quality attributes

| Attribute | How |
|-----------|-----|
| **Scalability** | Stateless service; pagination in the database with a size cap; indexes for every query; no N+1 (tested). Next steps: read replica for the GET endpoints, then a cache only if measurements require it. |
| **Performance** | Target p95 under 300 ms for about 50,000 vehicles; `scripts/perf-check.sh` measures it. |
| **Reliability** | Transactions; optimistic locking; the app waits for a healthy database; a database outage returns 503, not a stack trace; restart policy in Compose. |
| **Security** | Parameterized queries; validated input; role check on writes; errors never expose internals; secrets only from environment variables; non-root container. Gaps: see 11. |
| **Maintainability** | Package-by-feature; thin controllers; one rule per class; Flyway; tests named after behaviour; layered configuration validated at startup. |
| **Testability** | Injected `Clock`, constructor injection, real-database integration tests. |

## 11. Limitations and future work

- Authentication is a stub (headers). Replace the interceptor with JWT/OAuth2; controllers keep `@RequiresRole`.
- Inventory comes from seed data; a real system needs an import/sync from the dealer management system (including VIN format validation).
- No user interface (backend chosen). The API is ready for one; add CORS when a browser client exists.
- `/actuator/prometheus` must not be public in production.
- Seed dates are relative to the first start, so on an old database the demo ages drift. `docker compose down -v` resets them.
- The aging gauge uses the UTC date, so it can differ by a day from a dealership-local count.

## 12. Use of GenAI in the design phase

The assessment expects GenAI as a collaborator; this section describes how it was used for design. (Written from the project's actual conversation; adjust the wording to your own experience.)

**Strategy: analysis before code.** The first instruction to the AI forbade writing code until a full analysis was approved. It had to act as business analyst and architect and produce: requirements extraction, ambiguity list with documented assumptions, features with priorities, numbered functional and non-functional requirements, an edge-case catalogue, a database design with an ERD, architecture and API design, a task roadmap with completion criteria, and a testing strategy. That analysis became the backbone of this document and of the task IDs (T-01 to T-37) used throughout the build.

**What the AI contributed.** The edge-case catalogue (30 cases, later mapped to tests in `docs/analysis/edge-case-coverage.md`), the index design, the idea of turning age filters into date ranges, the append-only history, the RFC 7807 error contract, and the roadmap structure.

**How its design output was challenged and changed.**

| AI proposal | Outcome |
|-------------|---------|
| `CHECK (stock_in_date <= today)` in the database | Not possible in MySQL (no `CURDATE()` in CHECK). Moved to application logic. |
| Spring Security for the manager check | Replaced by a small interceptor: no large dependency for a stub. |
| MapStruct, Logback JSON encoder, Lombok-free entities | MapStruct and the encoder dropped (no unnecessary libraries); Lombok kept where it reduced boilerplate. |
| `CHAR(17)`, `SMALLINT` and `TIMESTAMP` columns | Changed to `VARCHAR`, `INT` and `DATETIME(6)` so Hibernate schema validation and the Java types agree. |
| Open question on which statuses count as inventory | Decided: IN_STOCK, RESERVED, IN_TRANSIT. |
| Manager name in the request body | Moved to the authenticated header so it cannot be forged in the body. |

**Verification of design decisions.** Each decision above was checked by running something: the schema by starting the app with Hibernate validation, the aging rule by boundary tests at 89/90/91 days, query behaviour by integration tests on real MySQL, and the no-N+1 claim by counting SQL statements.
