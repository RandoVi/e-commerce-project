# I Love Shopping 2 - Commerce Platform

## Table of Contents

- [Project Overview](#project-overview)
- [Database Schema](#database-schema)
- [Out-of-Stock Handling](#out-of-stock-handling)
- [Checkout Flow](#checkout-flow)
- [Payment Integration](#payment-integration)
- [Setup Instructions](#setup-instructions)
- [Testing & Verification](#testing--verification)

## Project Overview

I Love Shopping is a full-stack e-commerce platform featuring a modern shopping experience with guest and registered user support. This document guides users through testing the complete commerce functionality including shopping carts, checkout processes, and secure payment integration.

**Supported Features:**

- **Shopping Cart**: Guest & persistent user cart with real-time totals
- **Checkout**: Single-page flow with address validation and order summary
- **Payments**: Stripe sandbox integration with webhook callbacks
- **Order Management**: Queue-based status updates (RabbitMQ), email notifications, and cancellation
- **Security**: Encrypted sensitive data, PCI DSS compliance for payment handling

---

## Database Schema

The platform implements the following core entities to support shopping and payment flows:

### Entity Relationship Diagram

```
┌───────────────┐         ┌──────────────┐
│    Product    │         │ ProductStock │
├───────────────┤         ├──────────────┤
│ id (PK)       │◄────────│ id (PK)      │
│ name          │         │ productId(FK)│
│ price         │         │ quantity     │
│ description   │         │ reserved     │
│ thumbnail     │         └──────────────┘
└───────┬───────┘
        │
        │ 1:N
        │
┌───────▼───────────┐      ┌─────────────┐
│   Cart/CartItem   │      │    User     │
├───────────────────┤      ├─────────────┤
│ id (PK)           │      │ id (PK)     │
│ userId (FK)       │      │ email       │
│ productId (FK)    │      │ password    │
│ quantity          │      │ encrypted   │
│ isGuest           │      └─────────────┘
└───────┬───────────┘              △
        │                          │
        │ 1:N                      │ 1:N
        │                          │
        └──────────┬───────────────┘
                   │
            ┌──────▼──────────┐
            │     Order       │
            ├─────────────────┤
            │ id (PK)         │
            │ userId (FK)     │
            │ status          │
            │ createdAt       │
            │ encrypted*      │
            └──────┬──────────┘
                   │
        ┌──────────┼──────────┐
        │          │          │
    ┌───▼──┐  ┌───▼──┐  ┌───▼──┐
    │OrderAddress │ │OrderItems│ │Payment │
    ├────────┤ ├────────┤ ├────────┤
    │encrypted*  │ │ qty    │ │cardLast4*│
    │address │ │ amount │ │ status │
    └────────┘  └────────┘  └────────┘

    * Encrypted at rest
```

### Out-of-Stock Handling

**Scenario: User Attempts to Add Out-of-Stock Item**

- System checks `ProductStock.quantity - ProductStock.reserved`
- If available quantity = 0:
  - Item addition prevented
  - Error message displayed (see Error Scenarios)
  - "Notify Me" option offered to user

**Scenario: Item Becomes Out-of-Stock While in Cart**

- Checkout validation catches this
- User notified before payment attempt
- Option to proceed without item or remove it

**Database-Level Prevention**

- Stock reservation system:
  1. Cart item added → no reservation yet
  2. During checkout → quantity reserved
  3. Payment succeeds → stock decremented, reservation cleared
  4. Payment fails → reservation released

---

## Checkout Flow

### Single-Page Checkout

The checkout process is implemented as a single page with progressive disclosure:

**Step 1: Shipping Information**

```
┌─ Checkout ──────────────────────────┐
│ ✓ Cart Review  → Shipping → Payment │
│                                     │
│ Shipping Address                    │
│ ┌──────────────────────────────┐   │
│ │ Street Address [________]    │   │
│ │ City [________] State [__]   │   │
│ │ ZIP Code [_____] Country [__]│   │
│ └──────────────────────────────┘   │
│                                     │
│         [Continue to Payment]       │
└─────────────────────────────────────┘
```

**Step 2: Address Validation**

- Regex validation: URI RFC 3986 format
- Required fields: Street, City, State, ZIP, Country
- Format validation: ZIP code (format: 12345 or 12345-6789)
- Server-side validation (no trust in client input)

**Step 3: Payment Information**

```
┌─ Checkout ──────────────────────────┐
│ ✓ Cart Review → ✓ Shipping → Payment│
│                                     │
│ Payment Method                      │
│ ⦿ Credit Card #1  ○ Credit Card #2 │
│                                     │
│ Card Information                    │
│ ┌──────────────────────────────┐   │
│ │ [Stripe Elements Form]       │   │
│ │ Card Number, Expiry, CVC     │   │
│ └──────────────────────────────┘   │
│                                     │
│         [Place Order]               │
└─────────────────────────────────────┘
```

**Step 4: Order Summary**

- All items, quantities, and individual costs displayed
- Subtotal, tax, shipping, and total clearly shown
- Shipping address confirmation
- Payment method confirmation (last 4 digits only)

### Checkout Form Details

**Required Fields**

- Email address (validated format)
- Full Name
- Shipping Address (street, city, state, zip, country)
- Phone Number (optional but recommended)

**Pre-fill for Logged-in Users**

- Email: `${user.email}`
- Name: `${user.firstName} ${user.lastName}` (if stored)
- Address: From user profile (if previously saved)
- Phone: From user profile (if available)

**Form Submission**

1. Client-side validation (email, phone format, required fields)
2. Server-side validation (same checks + address format)
3. Payment processing (Stripe tokenization)
4. Order creation and status update

---

## Payment Integration

**Setup Requirements**

```bash
# ⚠️ Set Stripe keys before startup
export STRIPE_SECRET_KEY='sk_test_...'
export STRIPE_PUBLISHABLE_KEY='pk_test_...'
export STRIPE_WEBHOOK_SECRET='whsec_test_...'
docker compose up -d --build
```

### Secure Payment Processing

**PCI DSS Compliance**

- **No Card Details on Server**: Stripe Elements or similar tokenization used
- **Card data never sent to backend**: Client submits token, backend processes token only
- **Encrypted Transmission**: All communication over HTTPS
- **No Storage of Card Data**: Only last 4 digits stored in `Payment` table for reference
- **Compliance Explanation**: PCI DSS requires that applications not handling card data directly significantly reduce compliance scope. By using Stripe's hosted payment forms, we delegate card handling to a compliant third party, eliminating storage and processing of sensitive card details on our servers.

### Card Validation

**Client-Side Validation (Pre-Submission)**

- **Card Number**: Luhn algorithm check, supported brand detection
- **Expiry Date**: Format MM/YY, cannot be in the past
- **CVV**: 3-4 digit numeric validation
- Implementation: Stripe Elements handles this automatically

**Form Validation Sequence**

1. Card number valid (Luhn check)
2. Expiry not expired
3. CVV present and correct length
4. Billing address ZIP matches (if configured)
5. Form submission enabled only when all checks pass

### Payment Flow

**Successful Payment**

```
1. User submits checkout form
2. Client creates Stripe token (card tokenization)
3. Token sent to backend with order details
4. Backend creates stripe.PaymentIntent(amount, currency, metadata)
5. Backend responds with client_secret
6. Client confirms payment with Stripe.confirmPayment(client_secret)
7. Stripe processes charge and sends webhook: payment_intent.succeeded
8. Backend receives webhook, transitions order to PAID
9. Order processing begins (inventory update, email, etc.)
10. User sees confirmation page with order details
```

**Webhook Callback Processing**

- Backend endpoint: `POST /api/webhooks/stripe`
- Validates webhook signature (STRIPE_WEBHOOK_SECRET)
- Listens for:
  - `payment_intent.succeeded` → Order status = PAID
  - `payment_intent.payment_failed` → Order status = PAYMENT_FAILED
- Publishes message to RabbitMQ for async processing
- Returns 200 OK immediately (must be <5 seconds)

---

## Order Management

### Order Status Lifecycle

```
PROCESSING → PAID → PROCESSING → SHIPPED → DELIVERED
         ↓
    PAYMENT_FAILED (retryable)
         ↓
    PENDING (after retry)

CANCELLED (can be cancelled from PROCESSING state only)
```

**Status Definitions**

- **PROCESSING**: Order created, awaiting payment
- **PAID**: Payment succeeded, order confirmed
- **SHIPPED**: Order dispatched to shipping provider
- **DELIVERED**: Delivery confirmed
- **CANCELLED**: Order cancelled by user or admin
- **PAYMENT_FAILED**: Payment declined (retryable)

### Order Status Updates via RabbitMQ

**Async Processing Pipeline**

1. Webhook received: `payment_intent.succeeded`
2. Order status updated to `PAID`
3. Message published to RabbitMQ: `orders.payment.succeeded`
4. Backend consumers listen and:
   - Decrement inventory
   - Update order status to `PROCESSING`
   - Send email notification
   - Publish: `orders.processing`
5. Email consumer picks up and sends notification

### Encryption Implementation

**Java Implementation**

```java
// Converter applied to entity fields
@Converter(autoApply = true)
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) return null;
        byte[] encryptedBytes = encrypt(attribute, ENCRYPTION_KEY);
        return Base64.encoder.encodeToString(encryptedBytes);
    }

    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        byte[] encryptedBytes = Base64.decoder.decode(dbData);
        return decrypt(encryptedBytes, ENCRYPTION_KEY);
    }
}

// Usage in Entity
@Entity
public class OrderAddress {
    @Encrypted
    private String street;

    @Encrypted
    private String city;

    @Encrypted
    private String zipCode;
}
```

**Encryption Validation**

- All encrypted fields marked with `@Encrypted` annotation
- Converter auto-applies to these fields
- Decryption tested in: `EncryptionEndToEndTest.java`
- Key rotation policy: Change ENCRYPTION_KEY annually

### PCI DSS Compliance Explanation

**Why We Don't Store Card Data**

1. Stripe handles Payment Card Industry compliance
2. We never receive or process full card numbers
3. Only merchant (last 4 digits) stored in our database
4. Scope reduction: We're SAQ A (single form, token collection)

**Compliance Checklist**

- ✓ Using tokenized payments (Stripe Elements)
- ✓ HTTPS for all communication
- ✓ Secure password hashing (bcrypt)
- ✓ Encryption of sensitive data at rest
- ✓ No sensitive data in logs or error messages
- ✓ Regular security testing (unit & integration tests)
- ✓ Access control (authenticated endpoints only)

---

## Setup Instructions

### Prerequisites

- Docker & Docker Compose
- Node.js 18+ (for frontend development)
- Java 21 LTS (for backend development)
- Git

### Initial Setup

# I Love Shopping — Quick Dev Setup

The repository contains a Spring Boot backend and a Next.js frontend; the included setup script performs common checks, generates TLS certs for localhost, copies environment variables.

## Quick Start

### Prerequisites

- Docker + Docker Compose v2+
- Any terminal on Linux or Windows (Git Bash recommended)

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

## Testing & Verification

### Test Coverage

The platform includes comprehensive test suites covering:

- **Unit Tests**: Cart calculations, payment logic, inventory checks
- **Integration Tests**: Database operations, API endpoints
- **End-to-End Tests**: Complete user flows (registration → checkout → payment)

### Running Tests

**Payment Failure Tests**

`https://docs.stripe.com/testing?testing-method=card-numbers#declined-payments`

Test cards to simulate error-handling.

**All Tests**

```bash
./scripts/test-all.sh
```

**Backend Tests (Unit + Integration)**

```bash
./scripts/run-all-tests.sh backend
# or manually:
cd backend
mvn test
```

**Frontend Tests (Unit + Component)**

```bash
./scripts/run-all-tests.sh frontend
# or manually:
cd frontend
pnpm test
```

**E2E Tests (Full Stack)**

```bash
# Brings up test docker-compose stack, runs tests, tears down
./scripts/run-e2e.sh

# or run specific test
./scripts/run-e2e.sh smoke-test.js
```

**Load Tests (Consolidated Suite)**

```bash
cd load-tests
bash run-tests.sh

# include extreme stress scenario
RUN_ULTIMATE=1 bash run-tests.sh
```

**Load Test Documentation**

- Detailed scenario behavior, consolidation notes, thresholds, and metric interpretation:
  - `load-tests/README.md`
