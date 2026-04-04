# I Love Shopping 3

Full-stack e-commerce platform with Spring Boot backend, Next.js frontend, guest checkout, admin dashboard, and comprehensive security hardening.

## Table of Contents

- [Features](#-features) | [Quick Start](#quick-start) | [Testing](#-quick-testing) | [Documentation](#-documentation)

---

## 🛍️ Features

**Storefront:** Product catalog, search, cart, checkout (guest & registered), order confirmation, reviews with ratings  
**Admin:** Product/category/order/refund management, user roles, review moderation, bulk upload (JSON/CSV)  
**Security:** OAuth 2FA, encrypted PII/addresses, token rotation, rate limiting, PCI DSS compliant payments  
**Performance:** High-concurrency load testing (k6), optimized responsive design (320px–1440px)

---

## Quick Start

### Prerequisites

- Docker + Docker Compose v2+
- Node.js 18+ and `pnpm`
- Java 21 LTS (optional, for local backend dev)
- Git

### 1 — Clone the repo

```bash
git clone <repo-url> i-love-shopping3
cd i-love-shopping3
```

### 2 — Prepare environment & TLS (one-time)

Make the helper scripts executable and run the setup script. This creates a root `.env` (from `.env.example`), propagates env values to frontend/backend, and prepares locally-trusted TLS certs with `mkcert` when available:

```bash
chmod +x scripts/*
./scripts/setup-local-dev.sh
```

### 3 — Required API keys (add to root `.env`)

The project requires OAuth and reCAPTCHA keys for full functionality. Steps below are explicit — follow them carefully.

Google OAuth (create an OAuth 2.0 Client ID)

1. Open Google Cloud Console: https://console.cloud.google.com/apis/credentials
2. Select an existing project or create a new one.
3. Configure the OAuth consent screen (External for public testing): provide App name and Support email, save.
4. Under "Create credentials" → "OAuth client ID" choose "Web application".
5. Add **Authorized JavaScript origins**:

- https://localhost
- http://localhost:3000

6. Add **Authorized redirect URIs** (add the URIs your backend/frontend use):

- https://localhost/api/oauth/google/callback
- http://localhost:8080/api/oauth/google/callback
- http://localhost:3000/auth/callback
  (Adding all three is safe for local/dev; remove unused ones for production.)

7. Create the client and copy the **Client ID** and **Client Secret** into the root `.env` as `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`.

reCAPTCHA v3 (site + secret keys)

1. Open reCAPTCHA admin: https://www.google.com/recaptcha/admin/create
2. Label the site (e.g., "i-love-shopping-local"), choose **reCAPTCHA v3**, and add domains:

- localhost
- localhost:3000

3. Accept terms and create the site.
4. Copy the **Site Key** (use as `NEXT_PUBLIC_RECAPTCHA_V3_SITE_KEY`) and the **Secret Key** (use as `RECAPTCHA_V3_SECRET`) into the root `.env`.

Note: the repo also carries fallbacks for a v2 key (`RECAPTCHA_V2_SECRET`) used in some flows — if you need it, create a v2 key similarly and populate the env.

Stripe (test keys + webhook secret)

1. Open the Stripe Dashboard (test mode): https://dashboard.stripe.com/test/apikeys
2. If you don't have an account, create one — use the Dashboard in **Test mode** to obtain test API keys.
3. Copy the **Publishable key** (starts with `pk_test_...`) into your root `.env` as `STRIPE_PUBLISHABLE_KEY`.
4. Copy the **Secret key** (starts with `sk_test_...`) into your root `.env` as `STRIPE_SECRET_KEY`.
5. Configure webhooks:

- In the Dashboard go to **Developers → Webhooks** and create an endpoint for `https://localhost/api/webhooks/stripe` (or use the Stripe CLI to forward events locally).
- When you add the webhook, copy the **Signing secret** (starts with `whsec_...`) into your root `.env` as `STRIPE_WEBHOOK_SECRET`.

Quick local development with the Stripe CLI (recommended for forwarding webhooks):

```bash
# Install the CLI: https://stripe.com/docs/stripe-cli
stripe login
stripe listen --forward-to localhost:8080/api/webhooks/stripe
# The command prints a webhook signing secret (whsec_...). Add that to STRIPE_WEBHOOK_SECRET
```

Notes:

- Use Test mode keys for local development; do NOT commit real secret keys.
- For testing card flows, use Stripe's test card numbers: https://stripe.com/docs/testing

### 4 — Start the stack (recommended)

Start the full stack with Docker Compose (recommended):

```bash
docker compose up -d
# or to stream logs
docker compose up
```

You can also use the provided npm script which invokes docker-compose for backend-related services:

```bash
pnpm run backend
```

Open the storefront at `https://localhost` (nginx provides HTTPS using mkcert certs created by the setup script).

### 5 — Local frontend dev (optional, recommended while developing UI)

To run the frontend with hot-reload while keeping backend dockerized:

```bash
cd frontend
pnpm install
pnpm dev
```

Frontend dev server runs at `http://localhost:3000`. If you run the frontend without nginx, set `APP_BASE_URL=http://localhost:3000` in the root `.env` so autogenerated links and emails point to your local dev host.

### 6 — Local backend run (optional)

If you prefer to run the backend locally (not recommended for newcomers), start required infra services (Postgres, Redis, RabbitMQ, Mailpit) and run Spring Boot with Maven:

```bash
# start infra only
docker compose up -d postgres redis rabbitmq mailpit

# then run backend locally
mvn -f backend spring-boot:run
```

Notes

- This repository is Docker-first: Docker Compose ensures a consistent environment (DB, MQ, Redis, mail testing, TLS via nginx). Using the Docker flow is the recommended, supported path.
- Keep local frontend dev for hot-reload; prefer Docker for backend/service parity.
- After adding keys to `.env`, restart the Docker services so env changes propagate to containers: `docker compose down && docker compose up -d`.

## What the script does (high level)

- Ensures a root `.env` is present (copies from `.env.example` if missing)
- Propagates env vars to `frontend/.env.local` and backend env locations (to support local development)
- Checks for Docker
- Checks/installs `pnpm` (when requested) and offers Node.js install on apt systems
- Runs `./scripts/setup-https.sh` to create and install mkcert CA and certs

## Local Development

For the web-shop itself you only need Docker, but for local development additional tools are useful. The preferred local workflow is a dockerized backend with a locally run frontend (for hot-reload).

- Java 17+ (LTS) or 21 (if available)
- Maven 3.8+ (no Maven wrapper included; use your system `mvn`)
- Node.js 18+ and `pnpm` (or `npm`) — the frontend expects `pnpm`, but `npm` usually works
- Docker + Docker Compose v2+
- mkcert (for trusted localhost TLS, optional but recommended when using the included nginx)

Install dependencies and start the apps as follows:

- Frontend (local dev):
  - From the project root or inside the `frontend` folder:
    ```bash
    cd frontend
    pnpm install
    pnpm dev
    ```
  - The frontend dev server runs at `http://localhost:3000`.

- Backend (dockerized):
  - From the project root start the backend container and required services:
    ```bash
    pnpm run backend   # runs docker-compose up backend postgres rabbitmq redis mailpit -d
    ```

- Backend (local JVM run, optional):
  - If you prefer to run the backend without Docker(you need to run services manually), use your system Maven from the repo root:
    ```bash
    mvn -f backend spring-boot:run
    ```

If you are not using nginx (the repo includes an nginx reverse-proxy for HTTPS at `https://localhost`), set the root `.env` to use `APP_BASE_URL=http://localhost:3000` so generated links and emails point to your locally-hosted frontend. When using nginx the storefront is typically available at `https://localhost`.

## 🧪 Quick Testing

**Run all tests:**

```bash
./scripts/run-all-tests.sh backend   # Unit, API, security tests
./scripts/run-all-tests.sh frontend  # Frontend unit & component tests
./scripts/run-e2e.sh                 # End-to-end tests (full stack)
```

**Test key flows in UI:**
| Flow | Steps |
|------|-------|
| **Guest Checkout** | Add product → Cart → Checkout (guest) → Stripe test card → Confirm |
| **User Account** | Register (email verified) → Login with 2FA → Save address → Checkout |
| **Admin** | Navigate `/admin` → Create product → Bulk upload CSV → View orders |
| **Search & Filter** | Home → Search term → Apply filters → Sort results |
| **Reviews** | Purchase product → Submit review (1-5 stars) → Vote helpful → Sort by votes |
| **Load Test** | `bash load-tests/run-ultimate.sh` (test up to 5000 concurrent users) |

**Evidence:**

- Unit/API/Security tests: `backend/src/test/java/kood/{eshop,security,admin}/`
- Frontend tests: `frontend/__tests__/`
- Load test configs: `load-tests/**/*.js`
- Super-admin credentials: See [docs/SUPERADMIN.md](docs/SUPERADMIN.md)

## ♿ Accessibility & Semantic HTML

- Semantic landmarks are used across the app, including `main`, `header`, `nav`, `section`, `article`, and `aside`.
- Forms use explicit labels, logical heading structure, and visible focus states.
- The layout uses responsive containers and flexible wrapping so content remains readable at 200% zoom.
- Images include descriptive alt text, and interactive controls avoid icon-only meaning where possible.
- This is reflected in the frontend implementation and styles, not just in documentation.

## 🔐 Data Protection Notes

- Passwords are hashed with BCrypt rather than encrypted, which is the correct approach for credentials.
- Sensitive profile, address, token, and order metadata fields are encrypted at rest via the JPA string converter.
- Legacy plaintext rows are still readable through a backward-compatible decrypt fallback, allowing gradual re-saving through the encrypted path.
- Payment identifiers that are used for lookups remain handled carefully to avoid breaking existing workflows.

---

## 📊 Performance & Load Testing

- **Goal (P2)**: keep response time within **5s** and track **transaction throughput** under load.
- **Suite (consolidated)**: `smoke-test.js`, `guest-checkout-e2e.js`, `authenticated-checkout-e2e.js`, `rate-limiting-validation.js`, `threshold-breakpoint-test.js` (optional extreme: `ultimate-load-test.js`).
- **Evidence folder**: `load-tests/results/`.
- **How scenarios work**: see `load-tests/README.md` for scenario flow, metrics, and interpretation guidance.

### Load-Test Evidence (2026-04-03)

- `load-tests/results/smoke_20260403_221508.json`
- `load-tests/results/smoke_20260403_221508.log`
- `load-tests/results/rate_limit_20260403_221713.json`
- `load-tests/results/rate_limit_20260403_221713.log`
- `load-tests/results/threshold_20260403_223540.json`
- `load-tests/results/threshold_20260403_223540.log`

### Response-Time & Throughput Summary

| Scenario                                              | p95 Response Time | Max Response Time | Request Throughput |                 Transaction Throughput | 5s Target Status                       |
| ----------------------------------------------------- | ----------------: | ----------------: | -----------------: | -------------------------------------: | -------------------------------------- |
| Smoke (`smoke-test.js`)                               |          21.60 ms |          48.11 ms |         2.95 req/s |                            0.98 iter/s | ✅ Pass (p95 < 5s)                     |
| Rate-limit stress (`rate-limiting-validation.js`)     |           9.80 ms |        5149.41 ms |       333.22 req/s | 112.17 successful req/s (81.14 iter/s) | ⚠️ p95 pass, single-request max breach |
| Threshold breakpoint (`threshold-breakpoint-test.js`) |         293.74 ms |        6389.29 ms |      1231.76 req/s |                          396.69 iter/s | ✅ Threshold reached and captured      |

Source metrics are taken directly from k6 summary exports:

- `http_req_duration` (`p(95)`, `max`)
- `http_reqs.rate` (request throughput)
- `successful_requests.rate` and `iterations.rate` (transaction throughput)

### Performance Analysis

- **5s response-time objective** is met at service percentile level in both runs (`p95` well below 5000 ms).
- Under stress, throughput scales to **333.22 req/s** total request rate, with **112.17 successful transactions/s** and **81.14 iterations/s**.
- One outlier reached **5149.41 ms** in the rate-limit run, indicating tail-latency spikes at extreme load and/or contention windows.
- In the threshold run, first captured breach occurred at **elapsed 13,504 ms** with **duration 6,389.12 ms**, **status 200**, **method GET**, endpoint **`/api/health`**.
- At breach time, run-level throughput was **1231.76 req/s** with **396.69 iter/s**, and test status was **`BREAKPOINT REACHED (>= 5s)`**.
- Smoke run exposes functional instability (`products list 200` check failures), so latency is good but correctness is not yet release-gate quality.
- Rate-limit behavior is active and observable (high 429 volume), which protects backend capacity but impacts effective success rate.

Recommended follow-up:

1. Keep SLO gate as `p95 < 5000 ms` and add an additional tail guard (`p(99) < 5000 ms` or `max < 5000 ms`) for stricter control.
2. Stabilize failing smoke checks first, then re-run both scenarios to produce clean baseline evidence.
3. Publish trend snapshots per run date (p95, p99, throughput, fail rate) in this section for regression tracking.

## 🛡️ Security Hardening

- **Encryption**: Shipping addresses and sensitive PII are encrypted before persistence.
- **Rate Limiting**: Protected endpoints use a Token-bucket algorithm via Redis.

## 📚 Documentation

For detailed information, see:

- **[Security & Data Model](docs/I-Love-Shopping1.md)** — JWT, 2FA, database schema, token rotation
- **[Payment & Commerce](docs/I-Love-Shopping2.md)** — Checkout flow, Stripe integration, PCI DSS, order lifecycle
- **[Super-Admin Setup](docs/SUPERADMIN.md)** — Temporary password retrieval on first startup
- **[Role & Permission Matrix](docs/ROLE_PERMISSION_MATRIX.md)** — Least-privilege RBAC model and capability mapping
- **[Entity Relationship Diagram](docs/assets/erd.png)** — Visual database schema
- **[Load Testing Guide](load-tests/README.md)** — Consolidated scenarios, execution, metrics, and result interpretation

---

## ⚙️ Troubleshooting

**Ports in use:**

```bash
sudo lsof -i :3000  # Check port 3000
```

**Database migrations failed:**

```bash
docker compose logs -f backend
docker compose down -v && docker compose up -d --build  # Fresh DB
```

**Certificate not trusted:**

```bash
./scripts/setup-https.sh
# Import mkcert CA to browser: https://duckduckgo.com/?q=mkcert+browser+install
```

---

## References

- Project root: Setup scripts in `scripts/`
- RabbitMQ UI: http://localhost:15672 (guest/guest)
- Mailpit (email testing): http://localhost:8025
- Storefront: https://localhost (via nginx) or http://localhost:3000 (dev frontend)
