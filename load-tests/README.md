# Load Testing Guide

This directory contains the consolidated load-testing suite for the I Love Shopping platform.

## Consolidation Summary

- Canonical guest checkout scenario: `guest-checkout-e2e.js`
- Backward-compatible alias: `guest-checkout-scenario.js` (re-exports `guest-checkout-e2e.js`)
- Standard suite runner: `run-tests.sh`
- Extreme stress runner: `run-ultimate.sh`

This removes duplicate maintenance while keeping older script references working.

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

### 4) `threshold-breakpoint-test.js` — 5-second breakpoint detection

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

### 5) `ultimate-load-test.js` — Extreme stress envelope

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

## Running Tests

From repository root:

```bash
cd load-tests
bash run-tests.sh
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
