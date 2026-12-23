# cURL Examples

Start the stack first (`docker compose up --build -d`). The seed data has two dealerships:
id 1 = Downtown Motors, id 2 = Riverside Auto. Replace the ids as needed.
Interactive documentation: <http://localhost:8080/swagger-ui.html> (contract: `/v3/api-docs`).

On Windows PowerShell use `curl.exe` and wrap JSON in single quotes with doubled inner quotes, or use Git Bash.

## Reading (no headers needed)

```bash
# Dealerships
curl http://localhost:8080/api/v1/dealerships

# Inventory: default sort is oldest first, 20 per page
curl "http://localhost:8080/api/v1/dealerships/1/vehicles"

# Filters (combined with AND): make, model, min/max age, aging, current action
curl "http://localhost:8080/api/v1/dealerships/1/vehicles?make=toyota&model=corolla"
curl "http://localhost:8080/api/v1/dealerships/1/vehicles?minAgeDays=100&maxAgeDays=200"
curl "http://localhost:8080/api/v1/dealerships/1/vehicles?aging=true&hasAction=false"
curl "http://localhost:8080/api/v1/dealerships/1/vehicles?actionType=UNDER_REVIEW"

# Sorting and paging (sort fields: age, stockInDate, price, make, model, modelYear)
curl "http://localhost:8080/api/v1/dealerships/1/vehicles?sort=price,desc&page=0&size=5"

# Aging stock (more than 90 days), oldest first
curl "http://localhost:8080/api/v1/dealerships/1/vehicles/aging"

# One vehicle with its action history
curl "http://localhost:8080/api/v1/dealerships/1/vehicles/1"

# Dashboard numbers and dropdown values
curl "http://localhost:8080/api/v1/dealerships/1/inventory/summary"
curl "http://localhost:8080/api/v1/dealerships/1/inventory/filters"

# Action history of a vehicle, newest first
curl "http://localhost:8080/api/v1/dealerships/1/vehicles/1/actions"
```

## Logging an action (MANAGER only)

The author comes from the `X-User-Name` header. Header authentication is a stub for the MVP (see README).

```bash
curl -X POST "http://localhost:8080/api/v1/dealerships/1/vehicles/<AGING_VEHICLE_ID>/actions" \
  -H "Content-Type: application/json" \
  -H "X-User-Name: alice" \
  -H "X-User-Role: MANAGER" \
  -d '{"actionType":"PRICE_REDUCTION_PLANNED","note":"Reduce price by 8% next week"}'
```

Action types: `PRICE_REDUCTION_PLANNED`, `PRICE_REDUCED`, `PROMOTION_PLANNED`, `TRANSFER_TO_OTHER_DEALER`,
`WHOLESALE_AUCTION_PLANNED`, `UNDER_REVIEW`, `NO_ACTION_REQUIRED`. The note is optional (max 500 characters).

## Errors (all share one JSON shape)

```bash
curl -i "http://localhost:8080/api/v1/dealerships/1/vehicles?minAgeDays=100&maxAgeDays=50"   # 400 INVALID_FILTER
curl -i "http://localhost:8080/api/v1/dealerships/999/vehicles"                              # 404 NOT_FOUND
curl -i -X POST ".../vehicles/1/actions" -H "Content-Type: application/json" -d '{}'         # 401 UNAUTHORIZED
curl -i -X POST ".../vehicles/1/actions" -H "Content-Type: application/json" \
  -H "X-User-Name: vera" -H "X-User-Role: VIEWER" -d '{"actionType":"UNDER_REVIEW"}'         # 403 FORBIDDEN
```

| Status | `errorCode` | Meaning |
|--------|-------------|---------|
| 400 | `INVALID_REQUEST`, `INVALID_FILTER` | Bad body, parameter or filter combination |
| 401 / 403 | `UNAUTHORIZED` / `FORBIDDEN` | Missing identity / wrong role |
| 404 | `NOT_FOUND` | Unknown dealership or vehicle (also for another dealership's vehicle) |
| 409 | `CONFLICT` | Vehicle is sold, or it changed while the action was being saved |
| 422 | `BUSINESS_RULE_VIOLATION` | Vehicle is not aging (90 days or less) |
| 503 | `SERVICE_UNAVAILABLE` | Database not reachable |

Every response carries an `X-Correlation-Id` header; send your own to trace a request in the logs.

## Operations

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/prometheus | grep inventory_
```
