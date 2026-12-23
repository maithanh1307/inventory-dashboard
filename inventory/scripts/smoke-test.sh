#!/usr/bin/env bash
# End-to-end check of the running stack (docker compose up). Needs bash and curl.
#   bash scripts/smoke-test.sh                       (default http://localhost:8080)
#   BASE_URL=http://localhost:9090 DEALER_ID=2 bash scripts/smoke-test.sh
# Note: it logs one real action on a seed vehicle, so it changes the database a little.
set -u

BASE_URL="${BASE_URL:-http://localhost:8080}"
API="$BASE_URL/api/v1"
DEALER="${DEALER_ID:-1}"
PASS=0
FAIL=0
STATUS=""
BODY=""

call() { # call METHOD URL [extra curl args...] -> sets STATUS and BODY
  local method="$1" url="$2"
  shift 2
  local tmp
  tmp="$(mktemp)"
  STATUS="$(curl -s -o "$tmp" -w '%{http_code}' -X "$method" "$@" "$url")"
  BODY="$(cat "$tmp")"
  rm -f "$tmp"
}

expect() { # expect "name" expected_status [text the body must contain]
  local name="$1" status="$2" needle="${3:-}"
  if [[ "$STATUS" == "$status" && ( -z "$needle" || "$BODY" == *"$needle"* ) ]]; then
    echo "PASS  $name"
    PASS=$((PASS + 1))
  else
    echo "FAIL  $name (status $STATUS, expected $status${needle:+, body should contain: $needle})"
    FAIL=$((FAIL + 1))
  fi
}

first_id() { # first "id" in the body = id of the first vehicle in the page
  echo "$BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2
}

echo "Waiting for $BASE_URL to be ready (up to 120 s)..."
for _ in $(seq 1 60); do
  call GET "$BASE_URL/actuator/health/readiness"
  [[ "$STATUS" == "200" ]] && break
  sleep 2
done
expect "application is ready" 200 "UP"

JSON=(-H "Content-Type: application/json")
MANAGER=(-H "X-User-Name: smoke-test" -H "X-User-Role: MANAGER")
VIEWER=(-H "X-User-Name: viewer" -H "X-User-Role: VIEWER")

# ---- reading ----
call GET "$BASE_URL/actuator/health";                                   expect "health is UP" 200 "UP"
call GET "$API/dealerships";                                            expect "dealerships are listed" 200 "Downtown Motors"
call GET "$API/dealerships/$DEALER/vehicles";                           expect "inventory list" 200 "totalElements"
call GET "$API/dealerships/$DEALER/vehicles?make=honda&sort=price,desc"; expect "filter by make, sort by price" 200 "content"
call GET "$API/dealerships/$DEALER/vehicles?minAgeDays=100&maxAgeDays=50"; expect "min age above max age is rejected" 400 "INVALID_FILTER"
call GET "$API/dealerships/$DEALER/vehicles?sort=vin,asc";              expect "unsupported sort is rejected" 400 "INVALID_FILTER"
call GET "$API/dealerships/999999/vehicles";                            expect "unknown dealership is 404" 404 "NOT_FOUND"
call GET "$API/dealerships/$DEALER/inventory/summary";                  expect "summary" 200 "agingVehicles"
call GET "$API/dealerships/$DEALER/inventory/filters";                  expect "filter options" 200 "makes"

call GET "$API/dealerships/$DEALER/vehicles/aging?size=1";              expect "aging stock list" 200 "\"aging\":true"
AGING_ID="$(first_id)"
call GET "$API/dealerships/$DEALER/vehicles?aging=false&size=1"
FRESH_ID="$(first_id)"
echo "      using aging vehicle $AGING_ID and non-aging vehicle $FRESH_ID"

call GET "$API/dealerships/$DEALER/vehicles/$AGING_ID";                 expect "vehicle detail" 200 "actionHistory"

# ---- writing: role check and business rules ----
URL="$API/dealerships/$DEALER/vehicles/$AGING_ID/actions"
BODY_JSON='{"actionType":"PRICE_REDUCTION_PLANNED","note":"smoke test"}'
call POST "$URL" "${JSON[@]}" -d "$BODY_JSON";                          expect "no identity is 401" 401 "UNAUTHORIZED"
call POST "$URL" "${JSON[@]}" "${VIEWER[@]}" -d "$BODY_JSON";           expect "viewer role is 403" 403 "FORBIDDEN"
call POST "$URL" "${JSON[@]}" "${MANAGER[@]}" -d "$BODY_JSON";          expect "manager can log an action" 201 "\"loggedBy\":\"smoke-test\""
call POST "$URL" "${JSON[@]}" "${MANAGER[@]}" -d '{"note":"no type"}';  expect "missing actionType is 400" 400 "actionType"
call GET "$URL";                                                        expect "history shows the action" 200 "smoke test"
call POST "$API/dealerships/$DEALER/vehicles/$FRESH_ID/actions" "${JSON[@]}" "${MANAGER[@]}" -d "$BODY_JSON"
expect "non-aging vehicle is rejected" 422 "BUSINESS_RULE_VIOLATION"

# ---- observability ----
call GET "$BASE_URL/actuator/prometheus";                               expect "metrics: aging gauge" 200 "inventory_aging_vehicles"
expect "metrics: actions counter" 200 "inventory_actions_logged_total"
HEADERS="$(curl -s -D - -o /dev/null "$API/dealerships")"
if echo "$HEADERS" | grep -qi '^x-correlation-id:'; then
  echo "PASS  correlation id header is returned"; PASS=$((PASS + 1))
else
  echo "FAIL  correlation id header is missing"; FAIL=$((FAIL + 1))
fi

echo
echo "Result: $PASS passed, $FAIL failed"
[[ "$FAIL" -eq 0 ]]
