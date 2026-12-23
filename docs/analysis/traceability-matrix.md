# Traceability Matrix

PDF requirement -> feature -> API -> database -> tests.

| PDF requirement (Scenario B) | Feature | API | Database | Main tests |
|------------------------------|---------|-----|----------|------------|
| **B-1** Filterable inventory list (make, model, age) | List, filter, sort, paginate; vehicle detail; filter options | `GET /dealerships/{d}/vehicles`, `GET .../vehicles/{id}`, `GET .../inventory/filters` | `vehicle` + index `(dealership_id, status, stock_in_date)`, `(dealership_id, make, model)` | `InventoryApiIT`, `InventoryServiceTest`, `VehicleFilterRequestTest`, `VehicleSortingTest`, `VehicleRepositoryIT`, `VehicleDetailApiIT`, `FilterOptionsApiIT` |
| **B-2** Automatically identify and prominently display aging stock (>90 days) | `AgingPolicy`; `aging` flag on every row; dedicated aging list; KPIs | `GET .../vehicles/aging`, `aging=true` filter, `GET .../inventory/summary` | `vehicle.stock_in_date` (age is derived, never stored) | `AgingPolicyTest`, `AgingStockApiIT`, `InventorySummaryApiIT`, `EdgeCaseCatalogIT` |
| **B-3** Log and persist a status/action for each aging vehicle | Append-only action log; history; current action in lists; filter by action | `POST/GET .../vehicles/{id}/actions`, `actionType` / `hasAction` filters | `aging_action` + index `(vehicle_id, created_at DESC, id DESC)` | `AgingActionServiceTest`, `AgingActionApiIT`, `AgingActionRepositoryIT`, `ActionFilterApiIT`, `AgingActionConcurrencyIT` |
| **B-4** "Real-time" overview | Computed on every request, no cache | all GET endpoints | no stored age | `AgingPolicyTest`, `InventoryQueryCountIT` |

| PDF "Build for the future" | How it is addressed | Evidence |
|----------------------------|---------------------|----------|
| Scalability | Stateless app, horizontal scaling; DB-side pagination; indexes; no N+1 | `InventoryQueryCountIT`, `scripts/perf-check.sh` |
| Performance | Age filters become date ranges (index friendly); aggregate queries for KPIs | migration V4, `InventorySummaryService` |
| Reliability | One error format, transactions, optimistic locking, health checks, DB-ready startup | `GlobalExceptionHandlerTest`, `AgingActionConcurrencyIT`, `docker-compose.yml` |
| Maintainability | Package-by-feature, one place per rule (`AgingPolicy`), Flyway migrations | `docs/system-design/SYSTEM_DESIGN.md` |
| Observability | Correlation ids, request log, structured JSON logs, Micrometer metrics, health probes | `CorrelationIdFilterTest`, `InventoryMetricsTest`, `scripts/smoke-test.sh` |

| PDF deliverable | Where |
|-----------------|-------|
| System Design Document | `docs/system-design/SYSTEM_DESIGN.md` |
| README with build/run/test | `README.md` |
| AI Collaboration Narrative | `README.md` (section) and `docs/ai-collaboration/AI_COLLABORATION_NARRATIVE.md` |
| Tests of the core business logic | `src/test` |
| Video (5-10 minutes) | outline in `docs/video/video-outline.md` |
