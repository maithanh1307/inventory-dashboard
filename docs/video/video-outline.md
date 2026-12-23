# Video Outline (target 8 to 9 minutes; the PDF asks for 5 to 10)

Practise once with a timer. Keep the application running (`docker compose up --build -d`) with Swagger UI open in one tab and the repository in your editor.

| Time | Section | What to show and say |
|------|---------|----------------------|
| 0:00 - 0:45 | **1. Introduction** | Who you are in two sentences. Scenario B, the Intelligent Inventory Dashboard: dealership managers lose money on cars that sit unsold, so they need to see stock, spot vehicles over 90 days, and record what is being done. You chose the **backend** and stubbed the client with OpenAPI, cURL and Postman. |
| 0:45 - 2:30 | **2. System design** | Open `docs/system-design/SYSTEM_DESIGN.md`. Architecture diagram: layered modular monolith, stateless, MySQL, Docker. Walk one request: filter, controller, service, `AgingPolicy`, specification, index. Say why a monolith and not microservices. Show the ERD and the three key decisions: age is derived not stored; the action log is append-only; ages become date ranges so the index is used. |
| 2:30 - 4:15 | **3. Implementation highlights** | Pick three. (a) `AgingPolicy` and the 89/90/91 tests: one place owns the rule, with a test proving the SQL filter and the Java rule agree. (b) Optimistic locking: a vehicle sold during logging gives a 409, shown by `AgingActionConcurrencyIT`. (c) Error handling and observability: one error format with a correlation id, metrics at `/actuator/prometheus`. Mention the numbers: unit tests, integration tests on real MySQL (Testcontainers), coverage gate. |
| 4:15 - 5:45 | **4. AI collaboration story (1 to 2 minutes)** | Strategy: analysis before code, staged roadmap with completion criteria, "simple, no extra libraries" as a standing rule. Verification: you ran everything; real examples of AI output you caught and fixed (see the README narrative). Ownership: you can explain every class. Keep it concrete, two or three examples. |
| 5:45 - 7:45 | **5. Demo** | `docker compose up --build -d`, then `bash scripts/smoke-test.sh` (show it passing). In Swagger UI: list inventory; filter by make and age; open the aging list (oldest first, `aging: true`); open one vehicle; log an action as MANAGER with the headers; show the 401 without headers and the 403 as VIEWER; show the 422 for a vehicle at 90 days; refresh the list and show the current action; show `/inventory/summary`; show `/actuator/prometheus`. |
| 7:45 - 9:00 | **6. Learning and challenges** | What you learned (for example: schema validation catching mapping mistakes, testing concurrency with real commits, defining "age" precisely). Challenges: ambiguity of the requirements and how you documented assumptions; framework version differences (Spring Boot 4); empty IDE-generated stubs found by tests. What you would do next: JWT, ingestion API, caching only if measurements demand it. |

## Checklist from the PDF

- [ ] Brief introduction of yourself and your scenario
- [ ] Walkthrough of system design and implementation highlights
- [ ] AI collaboration summary (1 to 2 minutes)
- [ ] Brief demonstration of the application
- [ ] What you learned and the challenges you faced

## Demo commands (copy order)

```bash
cp .env.example .env
docker compose up --build -d
bash scripts/smoke-test.sh
# Swagger UI: http://localhost:8080/swagger-ui.html
```
