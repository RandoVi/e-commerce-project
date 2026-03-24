# I Love Shopping 2

This readme covers commerce flows, payment integration, and order processing.

## 🛒 What's Supported

- **Cart**: Guest & User cart persistence and merging.
- **Checkout**: Single-page flow with order summary and Address verification.
- **Payments**: Stripe sandbox integration with Webhook status propagation.
- **Ordering**: Queue-based status updates (RabbitMQ) and cancellation logic.

## 🚀 How to Run

```bash
# ⚠️ Set Stripe keys before startup
export STRIPE_SECRET_KEY='sk_test_...'
export STRIPE_PUBLISHABLE_KEY='pk_test_...'
docker compose up -d --build
```

- Storefront: `http://localhost:3000`
- RabbitMQ UI: `http://localhost:15672`

## 💳 Payment & Webhooks

- **Stripe**: The backend listens for `payment_intent.succeeded` to transition orders to `PAID`.
- **Messaging**: RabbitMQ handles the asynchronous order status updates from the payment provider to the core.

## 🧪 Verification (Tests)

```bash
./scripts/run-all-tests.sh backend # Run cart/order/payment suites
./scripts/run-all-tests.sh frontend # Run cart/checkout suites
```

Evidence located in `backend/src/test/java/kood/eshop/cart/`, `backend/src/test/java/kood/eshop/payment/`, and `backend/src/test/java/kood/eshop/messaging/`.
