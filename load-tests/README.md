# Load Testing Guide

This directory contains the consolidated load-testing suite for the I Love Shopping platform.

## Consolidation Summary

Canonical load-test scenarios:

- `smoke-test.js`
- `guest-checkout-e2e.js`
- `authenticated-checkout-e2e.js`
- `rate-limiting-validation.js`
- `threshold-breakpoint-test.js`
- `ultimate-load-test.js` for optional extreme stress validation

Legacy compatibility alias:

- `guest-checkout-scenario.js` re-exports `guest-checkout-e2e.js`

Runner scripts:

- `run-tests.sh` for the standard suite
- `run-ultimate.sh` for the extreme stress run

Non-benchmark utility scripts kept out of the consolidated runner:

- `utility/stripe-e2e.js`
- `utility/refund-e2e.js`
- `utility/concurrency-oversell.js`

This keeps the benchmark suite focused while preserving older script references and one-off diagnostic helpers.

## Scenario Catalog

### 1) `smoke-test.js` — Fast health baseline

**Purpose**

- Confirms key public endpoints are responding before heavier tests.

**Behavior**

- Executes batched GET requests against:
  - `/api/products?size=5`
  - `/api/categories`
  - `/api/health`

**Primary checks**

- Endpoint status checks (200)
- Basic failure-rate threshold
- Basic latency threshold

**Use when**

- You need a quick readiness signal.

---

### 2) `guest-checkout-e2e.js` — Core user journey

**Purpose**

- Simulates realistic guest shopping behavior end to end.

**Behavior (per virtual user iteration)**

1. Browse products (`/api/products`)
2. Open product details (`/api/products/{id}`)
3. Add item to cart (`/api/cart/items`)
4. Fetch cart (`/api/cart`)
5. Initiate checkout (`/api/orders/checkout`)
6. Confirm payment (`/api/orders/confirm-payment`)

**Primary checks/metrics**

- `checkout_success`
- `cart_add_success`
- `payment_success`
- request latency percentiles (`http_req_duration`)
- request failure rate (`http_req_failed`)

**Use when**

- You want realistic commerce-flow performance and reliability.

---

### 3) `rate-limiting-validation.js` — Abuse-protection validation

**Purpose**

- Verifies rate-limiting behavior under controlled traffic spikes.

**Behavior**

- Ramps traffic through phases (steady → spike → recovery)
- Hits public and sensitive endpoints (including checkout/login)
- Validates 429 behavior and response headers where applicable

**Primary checks/metrics**

- 429 occurrence tracking
- per-route rate-limit behavior
- latency and error-rate guardrails during enforcement

**Use when**

- You need to validate that protection mechanisms work and are observable.

---

### 4) `authenticated-checkout-e2e.js` — Logged-in critical journey

**Purpose**

- Simulates authenticated users completing the core commerce flow end to end.

**Behavior (per virtual user iteration)**

1. Login (`/api/auth/login`)
2. Browse products (`/api/products`)
3. Add item to cart (`/api/cart/items`)
4. Checkout (`/api/orders/checkout`)
5. Confirm payment (`/api/orders/confirm-payment`)
6. Verify account order access (`/api/orders/my-orders`)
7. Logout (`/api/auth/logout`)

**Required env vars**

- `AUTH_EMAIL`
- `AUTH_PASSWORD`

**Use when**

- You want to validate authenticated customer throughput and checkout reliability.

---

### 5) `threshold-breakpoint-test.js` — 5-second breakpoint detection

**Purpose**

- Detects the first request crossing the 5000ms threshold and aborts with evidence.

**Behavior**

- High-concurrency ramp profile
- Exercises product list, checkout, and health endpoints
- Calls `exec.test.abort(...)` immediately when request duration exceeds 5000ms

**Primary checks/metrics**

- p95 latency threshold
- first-breach event log (`[BREAKPOINT_CROSSED] ...`)
- throughput and failure context at breach

**Use when**

- You need to identify the load level where latency starts violating the 5s target.

---

### 6) `ultimate-load-test.js` — Extreme stress envelope

**Purpose**

- Pushes the platform to high concurrency to find bottlenecks and envelope limits.

**Behavior**

- Multi-stage ramp from warm-up to extreme target VUs
- Covers auth flow + discovery + cart + checkout + cleanup
- Aborts on first >5000ms request with structured diagnostics

**Primary checks/metrics**

- tail latency under extreme pressure
- throughput under peak load
- first hard threshold breach evidence

**Use when**

- You want maximum stress characterization (not routine CI).

---

### 7) Utility / diagnostic scripts

These scripts are useful for focused functional verification, but they are not part of the benchmark suite. They live in load-tests/utility/:

- `utility/stripe-e2e.js` — Stripe webhook and payment-status verification
- `utility/refund-e2e.js` — refund and cancel-flow verification
- `utility/concurrency-oversell.js` — custom Node-based concurrency probe

Use them when investigating payment, refund, or inventory issues; do not include them in the standard performance baseline.

---

## Recommended Test Plan

Use the following order when measuring performance objectives:

1. `smoke-test.js` — confirm the environment is healthy.
2. `guest-checkout-e2e.js` — measure the primary guest commerce flow.
3. `authenticated-checkout-e2e.js` — measure the logged-in commerce flow.
4. `rate-limiting-validation.js` — verify protections and expected 429 behavior separately from capacity runs.
5. `threshold-breakpoint-test.js` — ramp until the first request exceeds 5 seconds.
6. `ultimate-load-test.js` — run only when you need the maximum concurrency envelope and bottleneck discovery.

## Objectives Mapped to Scenarios

- **90% of requests within 2 seconds**: smoke, guest checkout, authenticated checkout
- **At least 50 concurrent users**: guest checkout and authenticated checkout at the 50-VU stage
- **At least 10 transactions per second**: guest checkout and authenticated checkout at peak stages
- **98% success during high traffic**: guest checkout, authenticated checkout, and rate-limit-free breakpoint runs
- **Error rate below 5%**: all benchmark scenarios, especially guest checkout and authenticated checkout

## Evidence to Capture

By the end of the benchmark run, record:

- the maximum concurrent users before response time exceeds 5 seconds
- expected throughput in transactions per second
- normal operating conditions and expected peak load
- the load level that drives CPU or memory above 90%
- the main bottlenecks seen in logs, metrics, and slowest endpoints

---

## Running Tests

From repository root:

```bash
cd load-tests
bash run-tests.sh
```

For authenticated checkout coverage, export credentials before running:

```bash
cd load-tests
AUTH_EMAIL=your-user@example.com AUTH_PASSWORD='your-password' bash run-tests.sh
```

Run standard suite + ultimate scenario:

```bash
cd load-tests
RUN_ULTIMATE=1 bash run-tests.sh
```

Run only ultimate scenario with safety pre-check:

```bash
cd load-tests
bash run-ultimate.sh
```

## Performance Outputs and Interpretation

Results are written under `load-tests/results/` as JSON summary exports.

Key output fields used in reporting:

- `metrics.http_req_duration.values['p(95)']`
- `metrics.http_req_duration.values.max`
- `metrics.http_reqs.values.rate`
- `metrics.http_req_failed.values.rate`
- scenario-specific custom metrics (for example `checkout_success`)

Interpretation guidance:

- **p95** indicates typical high-percentile user experience.
- **max** highlights tail spikes/outliers.
- **req/s** indicates request throughput.
- **failure rate** indicates reliability under load.
- Scenario custom rates reflect business-flow success (checkout/cart/payment).

## Why This Structure

The suite is intentionally layered:

- smoke baseline (fast gate)
- realistic business journey (guest checkout)
- security behavior validation (rate limits)
- explicit latency breakpoint capture (threshold)
- optional extreme envelope discovery (ultimate)

This gives both operational confidence and actionable bottleneck evidence without duplicating scenario logic.
