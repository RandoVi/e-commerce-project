#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT_DIR"

echo "Bringing up stack with test profile..."
# Bring up stack with test override
docker-compose -f docker-compose.yml -f docker-compose.test.yml up -d --build

# Wait for backend health
echo "Waiting for backend to be healthy at http://localhost:8080/actuator/health"
for i in {1..60}; do
  if curl -sSf http://localhost:8080/actuator/health >/dev/null 2>&1; then
    echo "Backend healthy"
    break
  fi
  echo "Waiting... ($i)"
  sleep 2
done

# Run e2e test using test webhook
echo "Running e2e tests (using test webhook)..."
export USE_TEST_WEBHOOK=1
node load-tests/utility/stripe-e2e.js

# Tear down
echo "Tearing down stack (keep volumes)..."
docker-compose -f docker-compose.yml -f docker-compose.test.yml down

echo "Done."