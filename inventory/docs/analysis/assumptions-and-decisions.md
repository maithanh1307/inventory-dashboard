# Assumptions and Decisions

The PDF is intentionally ambiguous ("If a requirement is unclear, make a reasonable assumption and document it").
This file lists every ambiguity found in the analysis phase and what was decided.

| ID | Question | Decision | Where it shows up |
|----|----------|----------|-------------------|
| AMB-01 | What does "age" measure? | Whole days from the **stock-in date** to today. Never stored, always computed. | `AgingPolicy` |
| AMB-02 | Is day 90 "aging"? | No. Aging means **more than** 90 days (day 91 onward). The threshold is configurable (`AGING_THRESHOLD_DAYS`, default 90, validated at startup). | `AgingPolicy`, `AgingProperties`, tests at 89/90/91 |
| AMB-03 | What does "real-time" mean? | Every response is computed from current data on request. No cache, so nothing can be stale. No push/WebSocket in the MVP. | all GET endpoints |
| AMB-04 | One dealership or many? | Many. Every endpoint is scoped to one dealership id; another dealership's data looks like "not found". | `/dealerships/{id}/...` |
| AMB-05 | Authentication? | A **stub**: `X-User-Name` and `X-User-Role` headers, checked only for logging an action (MANAGER). Reads are open. Real JWT/OAuth2 is future work. | `RoleAuthInterceptor` |
| AMB-06 | Are sold vehicles inventory? | No. Inventory = IN_STOCK, RESERVED, IN_TRANSIT. SOLD is excluded from lists, aging and KPIs. | `VehicleStatus.INVENTORY` |
| AMB-07 | "Status or proposed action": free text or fixed list? | A fixed list of 7 action types plus an optional note (max 500 characters). | `ActionType` |
| AMB-08 | One current value or a history? | **Append-only history.** The newest entry is the current action. Nothing is edited or deleted. | `aging_action` table |
| AMB-09 | Actions on non-aging vehicles? | Rejected (HTTP 422). Sold vehicles: HTTP 409. | `AgingActionService` |
| AMB-10 | Which filters? | make, model (case-insensitive, exact), min/max age, aging yes/no, current action type, has-action yes/no. Combined with AND. | `VehicleFilterRequest` |
| AMB-11 | Where does stock data come from? | No feed is specified, so demo data is seeded by a Flyway migration (2 dealerships, 22 vehicles). There is no create-vehicle API. | `V5__seed_demo_data.sql` |
| AMB-12 | Is a summary wanted? | Yes, as an extra: totals, aging share, average age and aging-by-action counts. | `/inventory/summary` |
| AMB-13 | Which vehicle fields? | VIN, make, model, year, trim, colour, price, currency, stock-in date, status. | `vehicle` table |
| AMB-14 | Frontend? | Backend chosen (allowed by the PDF). The client stub is Swagger UI + cURL + a Postman collection. | `docs/api` |
| AMB-15 | Time zones? | The stock-in date is a plain date. "Today" is the date in the **dealership's** time zone. Timestamps are stored in UTC and returned as UTC instants. | `Dealership.zoneId()`, `AgingPolicy` |

## Open questions from the analysis, and how they were answered

| ID | Question | Final decision |
|----|----------|----------------|
| OQ-01 | Age from stock-in date? | Yes |
| OQ-02 | Strict and fixed, or configurable? | Strict `>`, configurable, default 90 |
| OQ-03 | Authentication expected? | Header stub for the role check; documented as not secure by itself |
| OQ-04 | One or many dealerships? | Many |
| OQ-05 | Fixed action list or free text? | Fixed enum + optional note |
| OQ-06 | Current status or history? | Full history |
| OQ-07 | Actions only for aging vehicles? | Yes |
| OQ-08 | Duplicate submissions? | Allowed (two entries); no idempotency key in the MVP |
| OQ-09 | Rules for status transitions? | None. Any action can follow any other. It is a log, not a workflow. |
| OQ-10 | Vehicle fields? | See AMB-13 |
| OQ-11 | Summary endpoint? | Included |
| OQ-12 | Is computing on request "real-time"? | Yes |
| OQ-13 | Build tool and Java version? | Maven, Java 21, Spring Boot 4.2 |
| OQ-14 | Minimal UI? | No. OpenAPI + cURL + Postman |
| OQ-15 | Data volume for performance? | About 50,000 vehicles (`scripts/load-seed-large.sh`) |

## Deliberate departures from the original plan

| Plan | What was built | Why |
|------|----------------|-----|
| Spring Security with a header filter | A small `HandlerInterceptor` and `@RequiresRole` | Avoids a large library for a stub; the controllers do not change when real security replaces it |
| MapStruct mappers | Plain static mapper classes | Few, small mappings; no annotation processor needed |
| `logback-spring.xml` + JSON encoder | Spring Boot's built-in structured logging | No extra dependency |
| `CHECK (stock_in_date <= today)` | Checked in code | MySQL does not allow `CURDATE()` in a CHECK constraint |
| `@ManyToOne` associations | Plain `dealershipId` / `vehicleId` columns | Every query is already scoped by id; no lazy loading, no hidden N+1 queries |
