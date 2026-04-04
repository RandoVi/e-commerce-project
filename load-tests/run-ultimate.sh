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
export RATE_LIMITING_ENABLED="${RATE_LIMITING_ENABLED:-false}"

# SAFE CHECK: do a small burst of requests and fail if we observe any 429 responses
# This prevents accidentally running a heavy test against a rate-limited deployment.
echo "Performing safe pre-check for rate-limiting on $BACKEND_URL..."
echo "Note: If rate limiting is ENABLED on backend, you must disable it for load tests:"
echo "      Backend should start with: rate.limits.enabled=false"
echo ""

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
  echo ""
  echo "⚠️  Backend is returning 429 (rate limited) responses!"
  echo ""
  echo "To run load tests, you have two options:"
  echo ""
  echo "Option 1: DISABLE rate limiting (recommended for load testing)"
  echo "  Set environment variable: rate.limits.enabled=false"
  echo "  Then restart backend: mvn spring-boot:run -Dspring-boot.run.arguments='--rate.limits.enabled=false'"
  echo ""
  echo "Option 2: Use rate-limiting-validation test instead"
  echo "  Run: k6 run rate-limiting-validation.js"
  echo "  This test intentionally validates rate limiting behavior"
  echo ""
  exit 1
fi

echo "Pre-check passed (no 429 responses observed). Running ultimate load test now."
echo "Rate limiting: $RATE_LIMITING_ENABLED"
echo ""

set +e
k6 run "$TEST_FILE"
K6_EXIT=$?
set -e

if [ $K6_EXIT -eq 0 ]; then
  echo "Ultimate load test finished successfully."
else
  echo "Ultimate load test finished with exit code $K6_EXIT."
fi
