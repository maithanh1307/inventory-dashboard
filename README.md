# inventory-dashboard

A REST API that gives dealership managers a real-time overview of their vehicle stock, **automatically flags aging stock**
(in inventory for more than 90 days) and lets managers **log and persist an action** for each aging vehicle
(for example "Price Reduction Planned").

Built for the Keyloop technical assessment, **Scenario B: The Intelligent Inventory Dashboard** (domain: Supply).
I chose the **backend**; the client is stubbed with Swagger UI, cURL and a Postman collection.

| Document | Location |
|----------|----------|
| System Design Document | [`docs/system-design/SYSTEM_DESIGN.md`](docs/system-design/SYSTEM_DESIGN.md) |
| Assumptions and decisions | [`docs/analysis/assumptions-and-decisions.md`](docs/analysis/assumptions-and-decisions.md) |
| Edge-case coverage | [`docs/analysis/edge-case-coverage.md`](docs/analysis/edge-case-coverage.md) |
| Requirement traceability | [`docs/analysis/traceability-matrix.md`](docs/analysis/traceability-matrix.md) |
| API examples (cURL, Postman) | [`docs/api/`](docs/api) |
| AI collaboration narrative | [section below](#ai-collaboration-narrative) and [`docs/ai-collaboration/`](docs/ai-collaboration/AI_COLLABORATION_NARRATIVE.md) |

## Features

| Requirement | What the API does |
|-------------|-------------------|
| Inventory visualization | Paginated list of a dealership's vehicles; filter by make, model, age range, aging, current action; sort by age, price, make, model, year |
| Aging stock identification | Every row has `ageInDays` and `aging`; a dedicated oldest-first aging list; KPI summary |
| Actionable insights | Managers log an action (7 types + note) on an aging vehicle; full history is kept; the latest action shows in lists |
| Extras | Vehicle detail with history, filter dropdown values, optimistic locking, role check, metrics, correlation ids |

## Technology

Java 21, Spring Boot 4.2, Spring Data JPA, MySQL 8.4, Flyway, springdoc-openapi, Micrometer/Prometheus,
JUnit 5, Mockito, Testcontainers, JaCoCo, Docker and Docker Compose. Maven build.

## Quick start (Docker, recommended)

Prerequisite: Docker with Compose. Nothing else is needed to run the application.

```bash
cp .env.example .env                 # then edit the passwords if you like
docker compose up --build -d         # builds the image, starts MySQL, then the app
docker compose ps                    # both services should become "healthy"
```

| URL | What |
|-----|------|
| <http://localhost:8080/swagger-ui.html> | Interactive API documentation |
| <http://localhost:8080/v3/api-docs> | OpenAPI contract (save it with `bash scripts/export-openapi.sh`) |
| <http://localhost:8080/actuator/health> | Health |
| <http://localhost:8080/actuator/prometheus> | Metrics |

Demo data is created automatically: two dealerships (id 1 *Downtown Motors*, id 2 *Riverside Auto*) with 22 vehicles of different ages,
including 89, 90 and 91 days to show the boundary. Try it:

```bash
curl "http://localhost:8080/api/v1/dealerships/1/vehicles/aging"
```

Stop with `docker compose down` (add `-v` to also delete the database and reset the demo ages).

Optional Prometheus and Grafana: `docker compose -f docker-compose.yml -f docker-compose.observability.yml up -d --build`
(Prometheus <http://localhost:9090>, Grafana <http://localhost:3000>, login `admin` / `GRAFANA_PASSWORD`).

## Run locally without building the image

Prerequisites: JDK 21, Maven 3.9+, Docker (for MySQL).

```bash
cp .env.example .env
docker compose up -d mysql
mvn spring-boot:run                  # profile "dev": readable logs, SQL printed
```

## Build and test

```bash
mvn clean test       # unit tests, no Docker needed
mvn clean verify     # + integration tests on a real MySQL (Testcontainers, Docker must be running)
                     # + coverage report and the coverage gate
```

| Check | Command | Notes |
|-------|---------|-------|
| Unit tests (`*Test`) | `mvn test` | Business rules with mocks and a fixed clock |
| Integration tests (`*IT`) | `mvn verify` | Real MySQL 8.4 in a temporary container; Flyway runs the real migrations |
| Coverage | `mvn verify`, then open `target/site/jacoco/index.html` | Gate: at least 80 % line coverage per service class |
| End-to-end smoke test | `bash scripts/smoke-test.sh` | Against the running Docker stack |
| Performance check | `bash scripts/load-seed-large.sh` then `bash scripts/perf-check.sh` | 50,000 vehicles, target p95 < 300 ms. `... load-seed-large.sh clean` removes them. |
| Failure behaviour | `docker compose stop mysql`, call an endpoint (503), `docker compose start mysql` (recovers) | |

On Windows, run the `.sh` scripts in Git Bash or WSL.

## API overview

Base path `/api/v1`. Full details in Swagger UI and [`docs/api/curl-examples.md`](docs/api/curl-examples.md); Postman collection: [`docs/api/postman-collection.json`](docs/api/postman-collection.json).

| Method and path | Purpose |
|-----------------|---------|
| `GET /dealerships` | List dealerships |
| `GET /dealerships/{d}/vehicles` | Inventory. Query: `make`, `model`, `minAgeDays`, `maxAgeDays`, `aging`, `actionType`, `hasAction`, `page`, `size`, `sort` |
| `GET /dealerships/{d}/vehicles/aging` | Aging stock, oldest first |
| `GET /dealerships/{d}/vehicles/{id}` | One vehicle with action history |
| `POST /dealerships/{d}/vehicles/{id}/actions` | Log an action (**MANAGER only**) |
| `GET /dealerships/{d}/vehicles/{id}/actions` | Action history, newest first |
| `GET /dealerships/{d}/inventory/summary` | Totals, aging share, average age, aging by action |
| `GET /dealerships/{d}/inventory/filters` | Makes and models for dropdowns |

**Logging an action needs two headers** (authentication is a stub, see limitations):

```bash
curl -X POST "http://localhost:8080/api/v1/dealerships/1/vehicles/<ID>/actions" \
  -H "Content-Type: application/json" -H "X-User-Name: alice" -H "X-User-Role: MANAGER" \
  -d '{"actionType":"PRICE_REDUCTION_PLANNED","note":"Reduce by 8%"}'
```

Errors are RFC 7807 JSON with `errorCode` and `correlationId`. Main statuses: 400 invalid input, 401/403 identity or role, 404 not found, 409 conflict (vehicle sold or changed), 422 not aging, 503 database unavailable.

## Configuration

All settings come from environment variables (see `.env.example`). Secrets are never in the repository.

| Variable | Default | Purpose |
|----------|---------|---------|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `3306`, `inventory_db` | Database location (inside Compose the host is always `mysql`) |
| `DB_USER`, `DB_PASSWORD`, `DB_ROOT_PASSWORD` | see `.env.example` | Database credentials |
| `SERVER_PORT` | `8080` | Host port of the API |
| `SPRING_PROFILES_ACTIVE` | `dev` (`docker` in Compose) | `dev`: readable logs. `docker`: JSON logs |
| `AGING_THRESHOLD_DAYS` | `90` | A vehicle is aging when older than this. Invalid values (below 1) stop startup. |
| `PAGE_MAX_SIZE` | `100` | Maximum page size |
| `DB_POOL_SIZE` | `10` | Connection pool size |

## Observability

- **Logs:** every request has an `X-Correlation-Id` (use your own or get a generated one). It appears in every log line, the response header and error bodies. One log line per request.
- **Metrics:** `/actuator/prometheus` with HTTP, JVM and pool metrics plus `inventory_actions_logged_total` and `inventory_aging_vehicles`.
- **Health:** `/actuator/health`, with liveness and readiness probes.

## Project structure

```
src/main/java/com/vehicle/inventory
├── common/      config, error handling, logging filters, metrics, role check
├── dealership/  dealerships and time zones
├── inventory/   list, filters, detail, summary, filter options
├── aging/       AgingPolicy (the 90-day rule) and the aging view
└── actions/     append-only action history and its rules
src/main/resources/db/migration   Flyway: schema (V1-V4) and demo data (V5)
src/test                          unit tests (*Test) and integration tests (*IT)
docs/                             design, analysis, API examples, video outline
scripts/                          smoke test, performance check, OpenAPI export
```

## Key design decisions

- **Age is computed, never stored**, so it cannot go stale. "Today" is the date at the dealership's time zone.
- **One class owns the rule** (`AgingPolicy`); the SQL filter uses the same rule as a cutoff date, and a test proves they agree.
- **Append-only action history**; the newest entry is the current action. A vehicle sold while an action is being logged produces a 409 (optimistic locking).
- **No N+1 queries:** the current action of a whole page is loaded with one query (a test counts SQL statements).
- **Simple by choice:** no Spring Security, MapStruct or caching, because the requirements do not need them.

Everything that was ambiguous in the assessment is listed with its decision in [`docs/analysis/assumptions-and-decisions.md`](docs/analysis/assumptions-and-decisions.md).

## Known limitations

- **Authentication is a stub.** The role check trusts the `X-User-Name` and `X-User-Role` headers, so it is only safe behind a trusted gateway. Real JWT/OAuth2 is the next step; controllers would not change.
- Stock comes from seed data (there is no import API); VIN format validation belongs with such an API.
- No user interface (backend chosen). `/actuator/prometheus` should not be public in production.
- Seed ages are relative to the first start; `docker compose down -v` resets them.

## AI Collaboration Narrative

*(Adapt this section to your own experience. The evaluators want to hear how you directed and verified the AI.)*

I built this with an AI assistant (Claude) as a pair programmer and kept the role of architect, reviewer and owner.

### Strategy for guiding the AI

1. **Analysis before code.** My first instruction forbade writing code. The AI had to act as business analyst and architect and deliver requirements, ambiguities with documented assumptions, features with priorities, numbered functional and non-functional requirements, 30 edge cases, a database design, an architecture, a task roadmap with completion criteria and a test strategy. I reviewed and approved it before anything was built.
2. **Small, ordered tasks.** Implementation followed the roadmap in eight stages (T-01 to T-37). Each step had to explain what it implements, keep the code simple, follow the agreed architecture and add **no unnecessary libraries**. That last rule changed several AI proposals (no Spring Security, no MapStruct, no extra logging library).
3. **Structure first.** The folder and file structure was agreed before any implementation, so the AI had a target architecture to follow.
4. **Decisions stay with me.** When the AI offered options (for example how to treat reserved vehicles, or where the manager name comes from) I made and recorded the decision.

### How I verified and refined the output

I never accepted code without running it. The tests and the running application were the judge:

| What went wrong | How it was found | Fix |
|-----------------|------------------|-----|
| The AI wrote for Spring Boot 3.3 but my project uses Spring Boot 4: Flyway did not run | The app failed at startup with Hibernate "missing table" | Switched to `spring-boot-starter-flyway` |
| Test dependency from Boot 3 (`testcontainers:mysql`, generic container class) | Build and test failure | Moved to the Testcontainers 2 module and class |
| Empty IDE-generated constructors and a `zoneId()` returning `null` in my entities | Integration tests: `createdAt` was null, then a `NullPointerException` in `AgingPolicy` | Wrote real constructors and methods; kept the entities append-only (no setters) |
| My `AgingAction` entity drifted from the design (association instead of id, builder, setters) | Compile error and review against the design | Restored the agreed design |
| The manager name came from the request body, so it could be forged | Review of the security model | Moved to the authenticated header; a test proves the body value is ignored |
| Error responses from Spring itself had no `errorCode` | Listed as a known gap, then fixed in the testing stage | Handler adds the code; tests added |

I also reviewed each design against the requirements: for example MySQL cannot express "stock-in date not in the future" in a CHECK constraint, so that rule moved into the service (and is tested).

### How I ensured the final quality

- **Tests at several levels:** unit tests for rules with a fixed clock (including the 89/90/91 boundary), integration tests on a real MySQL via Testcontainers, API tests for every endpoint, a concurrency test with real commits (vehicle sold during logging), a parallel-logging test, and a test that counts SQL statements to prove there is no N+1 problem.
- **Edge cases tracked:** every one of the 30 analysed edge cases is mapped to a test or an explicit decision in [`docs/analysis/edge-case-coverage.md`](docs/analysis/edge-case-coverage.md).
- **Quality gate:** JaCoCo coverage report with a minimum for service classes.
- **End-to-end:** `scripts/smoke-test.sh` exercises the Docker stack, and `scripts/perf-check.sh` measures the response-time target on 50,000 vehicles.
- **Ownership:** I can explain every class and decision, and I wrote down the limitations (above) instead of hiding them.

More detail: [`docs/ai-collaboration/AI_COLLABORATION_NARRATIVE.md`](docs/ai-collaboration/AI_COLLABORATION_NARRATIVE.md).
