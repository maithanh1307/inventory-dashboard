#!/usr/bin/env bash
# Measures response times of the main read endpoints against the NFR target (p95 < 300 ms).
#   bash scripts/load-seed-large.sh      # first: ~50,000 vehicles
#   bash scripts/perf-check.sh
#   N=200 BASE_URL=http://localhost:8080 DEALER_ID=1 bash scripts/perf-check.sh
set -u

BASE_URL="${BASE_URL:-http://localhost:8080}"
DEALER="${DEALER_ID:-1}"
N="${N:-100}"
TARGET_MS=300
API="$BASE_URL/api/v1/dealerships/$DEALER"
EXIT=0

measure() { # measure "name" "url"
  local name="$1" url="$2"
  curl -s -o /dev/null "$url"            # warm-up: connection pool, JIT, caches
  for _ in $(seq 1 "$N"); do
    curl -s -o /dev/null -w '%{time_total}\n' "$url"
  done | sort -n | awk -v name="$name" -v target="$TARGET_MS" '
    { a[NR] = $1 * 1000 }
    END {
      p50 = a[int(NR * 0.50) < 1 ? 1 : int(NR * 0.50)]
      p95 = a[int(NR * 0.95) < 1 ? 1 : int(NR * 0.95)]
      verdict = (p95 < target) ? "OK" : "SLOW"
      printf "%-34s p50=%4.0f ms   p95=%4.0f ms   max=%4.0f ms   %s\n", name, p50, p95, a[NR], verdict
      exit (p95 < target) ? 0 : 1
    }'
}

echo "Requests per endpoint: $N   target: p95 < ${TARGET_MS} ms"
measure "list (default sort)"            "$API/vehicles"                                              || EXIT=1
measure "list (make+age+price sort)"     "$API/vehicles?make=Toyota&minAgeDays=100&sort=price,desc"   || EXIT=1
measure "list (page 50)"                 "$API/vehicles?page=50&size=20"                              || EXIT=1
measure "aging stock"                    "$API/vehicles/aging"                                        || EXIT=1
measure "aging, no action yet"           "$API/vehicles?aging=true&hasAction=false"                   || EXIT=1
measure "summary"                        "$API/inventory/summary"                                     || EXIT=1
measure "filter options"                 "$API/inventory/filters"                                     || EXIT=1
exit $EXIT
