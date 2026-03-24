# I Love Shopping 3

This readme covers the admin dashboard, bulk upload, security hardening, and performance testing.

## 🛠️ What's Supported

- **Admin Dashboard**: Comprehensive Management (Products, Users, Orders, Reviews).
- **Bulk Operations**: Large-scale product ingestion via JSON/CSV.
- **Security**: TLS, Rate Limiting, and Encryption-at-rest.
- **Performance**: High-concurrency stress testing suite (k6).

## 🚀 How to Run

```bash
# ⚠️ Ensure TLS certs are ready for HTTPS
./scripts/setup-local-dev.sh
```

- Admin Dashboard: `https://localhost/admin`
- Backend API Health: `http://localhost:8080/actuator/health`

## 📊 Performance & Load Testing

- **Suite**: Scripts in `load-tests/` evaluate the platform up to **3000 VUs**.
- **Results**: Evidence for **Transaction Throughput (RPS)** and response-time thresholds (p95) in `load-tests/results/`.

## 🛡️ Security Hardening

- **Encryption**: Shipping addresses and sensitive PII are encrypted before persistence.
- **Rate Limiting**: Protected endpoints use a Token-bucket algorithm via Redis.

## 🧪 Verification (Tests)

```bash
./scripts/run-all-tests.sh backend # Run admin/security/load-test suites
./scripts/run-all-tests.sh frontend # Run admin/UX suites
```

Evidence located in `backend/src/test/java/kood/eshop/admin/`, `backend/src/test/java/kood/security/`, and `load-tests/`.
