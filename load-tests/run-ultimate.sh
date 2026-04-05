#!/usr/bin/env bash
set -euo pipefail

# Run only the max-concurrency breakpoint test against a running backend.
# This script intentionally does NOT bring up test docker-compose stacks.

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR/load-tests"

BACKEND_URL="${BASE_URL:-http://localhost:8080}"
TEST_FILE="$(pwd)/max-concurrency-breakpoint-test.js"

if ! command -v k6 &> /dev/null; then
  echo "k6 is not installed. Install it first: https://k6.io/docs/getting-started/installation/"
  exit 1
fi

echo "Running Max-Concurrency Breakpoint Test against $BACKEND_URL"

export BASE_URL="$BACKEND_URL"
export BREAKPOINT_MS="${BREAKPOINT_MS:-5000}"

echo "Running with breakpoint target ${BREAKPOINT_MS}ms"

set +e
k6 run "$TEST_FILE"
K6_EXIT=$?
set -e

if [ $K6_EXIT -eq 0 ]; then
  echo "Max-concurrency breakpoint test finished successfully."
else
  echo "Max-concurrency breakpoint test finished with exit code $K6_EXIT."
fi
