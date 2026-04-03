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
git clone <repo-url> i-love-shopping2
cd i-love-shopping2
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
- Load test configs: `load-tests/*.js`
- Super-admin credentials: See [docs/SUPERADMIN.md](docs/SUPERADMIN.md)

---

## 📊 Performance & Load Testing

- **Suite**: Scripts in `load-tests/` evaluate the platform up to **3000 VUs**.
- **Results**: Evidence for **Transaction Throughput (RPS)** and response-time thresholds (p95) in `load-tests/results/`.

### Latest Run Analysis (2026-04-03)

- **Smoke run evidence**:
  - `load-tests/results/smoke_20260403_221508.json`
  - `load-tests/results/smoke_20260403_221508.log`
- **Rate-limiting evidence**:
  - `load-tests/results/rate_limit_20260403_221713.log`

Observed smoke metrics (`k6` summary export):

- `http_reqs`: **30** total (**2.95 req/s**)
- `http_req_duration` p95: **21.60ms**
- `http_req_duration` average: **7.63ms**
- `http_req_failed`: **30.00%**

Interpretation:

- Baseline latency is low (p95 < 25ms) under smoke traffic.
- Functional success is below target due to endpoint-level failures in the smoke scenario (`products list 200` check failures).
- Rate-limiting validation reached high concurrency and produced progressive load logs; keep this run as behavioral evidence while adding a shortened profile for deterministic CI exports.

Recommended next actions:

- Stabilize failing smoke route checks before treating smoke as a release gate.
- Add a CI-friendly short profile for `rate-limiting-validation.js` (short stages + guaranteed JSON export).
- Re-run smoke and rate-limit tests after fixes and track deltas in this section.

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
