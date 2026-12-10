#!/usr/bin/env bash
# End-to-end check of the running stack: register, login, call a protected API.
set -euo pipefail

AUTH="${AUTH_URL:-http://localhost:8081}"
TICKETS="${TICKETS_URL:-http://localhost:8080}"
EMAIL="smoke-$(date +%s)@example.com"
PASSWORD="correct horse battery"

curl -fsS -X POST "$AUTH/auth/register" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" > /dev/null

TOKEN=$(curl -fsS -X POST "$AUTH/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" | jq -er .accessToken)

code=$(curl -s -o /dev/null -w '%{http_code}' "$TICKETS/tickets")
[ "$code" = "401" ] || { echo "expected 401 without a token, got $code"; exit 1; }

ID=$(curl -fsS -X POST "$TICKETS/tickets" -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"title":"smoke test","priority":"LOW"}' | jq -er .id)

curl -fsS "$TICKETS/tickets/$ID" -H "Authorization: Bearer $TOKEN" \
  | jq -e '.title == "smoke test"' > /dev/null

echo "smoke test passed"