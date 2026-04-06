# Load Tests (Consolidated to 2 Tests)

This directory now contains **exactly two canonical load tests**:

1. `platform-critical-load-test.js`
2. `max-concurrency-breakpoint-test.js`

These two tests cover all requested performance evidence and produce a consolidated report with transaction throughput.

## Test 1: `platform-critical-load-test.js`

Purpose: generic critical-flow validation for normal + peak traffic.

It validates:

- 90% of user requests complete within 2 seconds
- Throughput of at least 10 transactions/second
- 98% transaction success during high traffic
- Error rate below 5%
- Platform behavior while sustaining 50 concurrent users

Flow mix per iteration:

- Browsing and discovery
- Guest checkout (critical path)
- Authenticated checkout (if `AUTH_EMAIL` and `AUTH_PASSWORD` are provided; otherwise guest checkout fallback)

Load profile:

- Normal operating scenario (`EXPECTED_NORMAL_TPS`, default 10 TPS)
- Peak operating scenario (`EXPECTED_PEAK_TPS`, default 20 TPS)
- 50-concurrent-user validation window

## Test 2: `max-concurrency-breakpoint-test.js`

Purpose: find the **maximum safe concurrent users** before response time exceeds 5 seconds.

It ramps concurrency in stages and aborts at first request over the breakpoint (`BREAKPOINT_MS`, default 5000).

Outputs:

- Maximum concurrent users before >5s latency
- Maximum observed concurrent users
- Throughput (req/s and tx/s)
- Success/error rates
- p95/p99/max latency

## Consolidated Runner and Report

Run both tests and generate a single markdown report:

```bash
cd load-tests
bash run-tests.sh
```

Generated artifacts:

- `results/<timestamp>/platform-critical-summary.json`
- `results/<timestamp>/max-concurrency-summary.json`
- `results/<timestamp>/platform-critical.log`
- `results/<timestamp>/max-concurrency.log`
- `results/<timestamp>/load-test-report.md`

The report includes:

- Transaction throughput
- Normal operating and peak throughput expectations
- Maximum safe concurrency before 5s latency breach
- CPU/memory peak usage (when Docker backend container is discoverable)
- First sample where CPU or memory exceeds 90% (if reached)
- Performance bottleneck indicators (latency and failure pressure)

## Environment Variables

- `BASE_URL` (default: `http://localhost:8080`)
- If `BASE_URL` is set to `https://localhost` / `:443` / `:80`, runners auto-switch to `http://localhost:8080` to avoid nginx `limit_req` skewing benchmark results.
- `ALLOW_NGINX_BASE_URL=true` (optional, keeps nginx URL if you explicitly want to test through nginx)
- `AUTH_EMAIL` (optional, enables authenticated path in Test 1)
- `AUTH_PASSWORD` (optional, enables authenticated path in Test 1)
- `EXPECTED_NORMAL_TPS` (default: `10`)
- `EXPECTED_PEAK_TPS` (default: `20`)
- `BREAKPOINT_MS` (default: `5000`)
- `BACKEND_CONTAINER` (optional, explicit Docker container for CPU/memory stats)

## Run only breakpoint test

```bash
cd load-tests
bash run-ultimate.sh
```

## Rate-limiter-removed benchmark variant

For capacity runs, use the test compose overlay so the backend starts with
`APP_RATE_LIMITING_ENABLED=false`. That removes throttling from the benchmark path and
lets the load tests measure service capacity rather than 429 behavior.

Example:

```bash
docker compose -f docker-compose.yml -f docker-compose.test.yml up -d --build
cd load-tests
bash run-tests.sh
```

## Utility folder status

`load-tests/utility/` is intentionally retained.

It is not part of the canonical performance benchmark suite, but is still used by E2E/support workflows (for example, `scripts/run-e2e.sh` calls `load-tests/utility/stripe-e2e.js`).
