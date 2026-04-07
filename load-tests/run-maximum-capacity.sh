#!/usr/bin/env bash
set -euo pipefail

# Run only the max-concurrency breakpoint benchmark against a running backend.
# This script intentionally does NOT bring up benchmark docker-compose stacks.

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR/load-tests"

BACKEND_URL="${BASE_URL:-http://localhost:8080}"
TEST_FILE="$(pwd)/max-concurrency-breakpoint-test.js"

normalize_backend_url() {
  local configured="$1"
  local allow_nginx="${ALLOW_NGINX_BASE_URL:-false}"

  if [ "$allow_nginx" = "true" ]; then
    echo "$configured"
    return
  fi

  case "$configured" in
    https://localhost|https://localhost:443|http://localhost|http://localhost:80|https://127.0.0.1|https://127.0.0.1:443|http://127.0.0.1|http://127.0.0.1:80)
      echo "http://localhost:8080"
      return
      ;;
    *)
      echo "$configured"
      return
      ;;
  esac
}

RESOLVED_BACKEND_URL="$(normalize_backend_url "$BACKEND_URL")"
if [ "$RESOLVED_BACKEND_URL" != "$BACKEND_URL" ]; then
  echo "⚠ BASE_URL points to nginx ($BACKEND_URL); using direct backend $RESOLVED_BACKEND_URL to avoid nginx rate limits."
fi
BACKEND_URL="$RESOLVED_BACKEND_URL"

if ! command -v k6 &> /dev/null; then
  echo "k6 is not installed. Install it first: https://k6.io/docs/getting-started/installation/"
  exit 1
fi

echo "Running max-concurrency-breakpoint-test.js against $BACKEND_URL"

export BASE_URL="$BACKEND_URL"
export BREAKPOINT_MS="${BREAKPOINT_MS:-5000}"

echo "Running with breakpoint target ${BREAKPOINT_MS}ms"

set +e
k6 run "$TEST_FILE"
K6_EXIT=$?
set -e

if [ $K6_EXIT -eq 0 ]; then
  echo "max-concurrency-breakpoint-test.js finished successfully."
else
  echo "max-concurrency-breakpoint-test.js finished with exit code $K6_EXIT."
fi
