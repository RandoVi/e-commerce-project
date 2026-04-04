# Utility Load-Test Scripts

These scripts are not part of the main performance suite.

## Scripts

- `stripe-e2e.js` — Stripe webhook and payment-status verification
- `refund-e2e.js` — refund and cancel-flow verification
- `concurrency-oversell.js` — custom Node-based concurrency probe

## Use Cases

Use these when investigating payment, refund, inventory, or concurrency-edge issues.

Do not include them in the standard benchmark run.
