# Edge-Case Coverage

Every edge case from the Phase 4 analysis, mapped to the test (or decision) that covers it.
Status: **Covered** = automated test, **Manual** = checked with a script or by hand, **Accepted** = deliberately not covered (reason given).

| ID | Scenario | Status | Covered by |
|----|----------|--------|------------|
| EC-01 | `minAgeDays` > `maxAgeDays` | Covered | `VehicleFilterRequestTest`, `InventoryApiIT` (400 `INVALID_FILTER`) |
| EC-02 | Negative or non-numeric age | Covered | `VehicleFilterRequestTest`, `InventoryApiIT` |
| EC-03 | Make/model casing and blanks | Covered | `InventoryApiIT` (case-insensitive match, blank ignored) |
| EC-04 | Unknown make or model | Covered | `InventoryApiIT` (empty page, 200) |
| EC-05 | Dealership with no vehicles | Covered | `InventoryApiIT`, `InventorySummaryApiIT`, `InventorySummaryServiceTest`, `AgingActionServiceTest` (no empty `IN ()` query) |
| EC-06 | Page or size out of range | Covered | `PageRequestFactoryTest`, `InventoryApiIT`, `InventoryServiceTest` |
| EC-07 | Unknown dealership | Covered | `DealershipServiceTest`, API tests of every endpoint (404) |
| EC-08 | Invalid sort field or direction | Covered | `VehicleSortingTest`, `InventoryApiIT` |
| EC-09 | Exactly 90 days is not aging, 91 is | Covered | `AgingPolicyTest`, `InventoryApiIT`, `AgingStockApiIT`, `AgingActionApiIT`, `InventorySummaryApiIT` |
| EC-10 | Stock-in date in the future | Covered | `AgingPolicyTest`, `InventoryApiIT` (age 0, never aging) |
| EC-11 | Time zones around midnight | Covered | `AgingPolicyTest` (London vs Vietnam), `EdgeCaseCatalogIT` (Pacific/Pago_Pago vs Pacific/Kiritimati, list and database filter) |
| EC-12 | Invalid threshold configuration | Covered | `AppConfigTest` (0 and negative values stop startup) |
| EC-13 | Action on a non-aging vehicle | Covered | `AgingActionServiceTest`, `AgingActionApiIT` (422) |
| EC-14 | Action on a sold vehicle | Covered | `AgingActionServiceTest`, `AgingActionApiIT` (409) |
| EC-15 | Missing or invalid action type | Covered | `AgingActionApiIT` (400, per-field errors) |
| EC-16 | Oversized or malicious note | Covered | `AgingActionApiIT` (501 characters rejected), `EdgeCaseCatalogIT` (script tags stored and returned as plain text) |
| EC-17 | Duplicate submission | Covered | `AgingActionApiIT` (allowed, two entries, by decision OQ-08) |
| EC-18 | Two managers log at the same time | Covered | `ParallelActionLoggingIT` (8 threads, all stored, history ordered) |
| EC-19 | Vehicle sold while an action is logged | Covered | `AgingActionConcurrencyIT` (commit fails, nothing saved), `SecurityAndConcurrencyErrorMappingTest` (maps to 409) |
| EC-20 | Vehicle of another dealership | Covered | `VehicleRepositoryIT`, `AgingActionApiIT`, `VehicleDetailApiIT` (404) |
| EC-21 | Missing identity | Covered | `RoleAuthInterceptorTest`, `SecurityApiIT` (401) |
| EC-22 | Wrong role | Covered | `RoleAuthInterceptorTest`, `SecurityApiIT` (403) |
| EC-23 | MySQL down at startup | Manual | Compose `depends_on: service_healthy`. Check: `docker compose stop mysql`, then `docker compose restart app`, and watch it wait. |
| EC-24 | MySQL drops during a request | Covered + Manual | `GlobalExceptionHandlerTest` (503, no internal details). Manual: `docker compose stop mysql`, then call any endpoint. |
| EC-25 | Transaction failure rolls back | Covered | `AgingActionConcurrencyIT`, `AgingActionApiIT` (rejected action not saved) |
| EC-26 | Duplicate VIN | Covered | `VehicleRepositoryIT` (unique constraint) |
| EC-27 | Invalid VIN format | Accepted | No API creates vehicles (stock comes from migrations), so there is no input to validate. The database enforces length 17 (`CHECK`). A format validator is future work for an import API. |
| EC-28 | Client disconnects mid-request | Accepted | Nothing to test in the application: reads change nothing and the write is one transaction, so a lost response cannot leave half-written data. |
| EC-29 | Action status transitions | Accepted | By decision OQ-09 any action may follow any other. `AgingActionApiIT` shows arbitrary sequences are stored. |
| EC-30 | Very large inventory | Manual | `scripts/perf-check.sh` against 50,000 vehicles. Index design in migration V4. `InventoryQueryCountIT` proves there is no N+1. |
