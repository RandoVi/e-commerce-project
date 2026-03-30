#!/usr/bin/env bash
set -euo pipefail

# Run only the ultimate load test against a running backend.
# This script intentionally does NOT bring up test docker-compose stacks
# — it's intended to run against your normal development or staging instance.

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR/load-tests"

BACKEND_URL="${BASE_URL:-http://localhost:8080}"
TEST_FILE="$(pwd)/ultimate-load-test.js"

if ! command -v k6 &> /dev/null; then
  echo "k6 is not installed. Install it first: https://k6.io/docs/getting-started/installation/"
  exit 1
fi

echo "Running Ultimate Load Test against $BACKEND_URL"

export BASE_URL="$BACKEND_URL"

# SAFE CHECK: do a small burst of requests and fail if we observe any 429 responses
# This prevents accidentally running a heavy test against a rate-limited deployment.
echo "Performing safe pre-check for rate-limiting on $BACKEND_URL..."
BAD=0
for i in 1 2 3 4 5; do
  HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" "$BACKEND_URL/api/products?size=1") || HTTP_CODE=000
  echo "  try $i -> HTTP $HTTP_CODE"
  if [ "$HTTP_CODE" = "429" ]; then
    BAD=1
    break
  fi
done

if [ "$BAD" -eq 1 ]; then
  echo "Refusing to run ultimate load test: backend appears rate-limited (received 429)."
  echo "Start the backend with rate limiting disabled (e.g. set rate.limits.enabled=false) or run against a staging instance."
  exit 1
fi

echo "Pre-check passed (no 429 responses observed). Running ultimate load test now."

set +e
k6 run "$TEST_FILE"
K6_EXIT=$?
set -e

if [ $K6_EXIT -eq 0 ]; then
  echo "Ultimate load test finished successfully."
else
  echo "Ultimate load test finished with exit code $K6_EXIT."
fi
