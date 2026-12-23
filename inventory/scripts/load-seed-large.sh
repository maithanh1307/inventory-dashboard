#!/usr/bin/env bash
# Adds (or removes) 50,000 test vehicles in the running MySQL container.
#   bash scripts/load-seed-large.sh        # add
#   bash scripts/load-seed-large.sh clean  # remove them again
set -euo pipefail

if [[ -f .env ]]; then
  set -a
  # shellcheck disable=SC1090
  source <(tr -d '\r' < .env)   # tr: tolerate Windows line endings
  set +a
fi
: "${DB_USER:?DB_USER is not set (copy .env.example to .env)}"
: "${DB_PASSWORD:?DB_PASSWORD is not set}"
: "${DB_NAME:?DB_NAME is not set}"

run_sql() {
  docker exec -i inventory-mysql mysql -u"$DB_USER" -p"$DB_PASSWORD" "$DB_NAME"
}

if [[ "${1:-load}" == "clean" ]]; then
  echo "Removing the load-test vehicles..."
  run_sql <<'SQL'
DELETE FROM aging_action WHERE vehicle_id IN (SELECT id FROM vehicle WHERE vin LIKE 'PRF%');
DELETE FROM vehicle WHERE vin LIKE 'PRF%';
SQL
else
  echo "Adding 50,000 vehicles (takes a few seconds)..."
  run_sql < scripts/load-seed-large.sql
fi

echo "Vehicles now in the database:"
echo "SELECT COUNT(*) AS vehicles FROM vehicle;" | run_sql
