#!/usr/bin/env bash
# Saves the live API contract as docs/api/openapi.yaml (the app must be running).
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080}"
mkdir -p docs/api
curl -sf "$BASE_URL/v3/api-docs.yaml" -o docs/api/openapi.yaml
echo "Saved docs/api/openapi.yaml ($(wc -l < docs/api/openapi.yaml) lines)"
