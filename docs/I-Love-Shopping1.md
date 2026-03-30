# I Love Shopping 1

This readme covers the core security, data model, and search foundations.

## 🛡️ Identity & Security Deep-Dive

- **JWT**: Header (HS512), Payload (Claims/JTI), and Signature.
- **Rotation**: Refresh tokens are single-use; a new pair is issued on every refresh.
- **Storage**: Access tokens are in **HttpOnly Cookies** for XSS protection.

- **Products**: A default catalogue of products is provided by a database, ready for browsing.
- **Products**: The database includes a seeded product catalogue (images, categories, brands, inventory) accessible through the storefront with search and filtering.

## 🚀 How to Run

## 📊 Data Model & ACID

### 1. Visual Entity Relationship Diagram (ERD)

**Static Diagram:**

![Database Schema](./docs/assets/erd.png)

<details>
<summary>🛠️ View Mermaid Schema (Click to Expand)</summary>

```mermaid
erDiagram
    USERS ||--o| CART : "owns"
    USERS ||--o{ ORDERS : "places"
    USERS ||--o{ REVIEWS : "writes"
    USERS ||--o{ REFRESH_TOKEN : "has"
    USERS ||--o{ EMAIL_VERIFICATION : "has"
    USERS ||--o{ PASSWORD_RESET : "has"
    USERS ||--o{ BACKUP_CODES : "has"
    USERS ||--o{ TOKEN_BLACKLIST : "revokes"

    CART ||--o{ CART_ITEM : "contains"
    CART_ITEM }o--|| PRODUCT : "references"

    PRODUCT ||--o{ PRODUCT_IMAGE : "has"
    PRODUCT }o--|| PRODUCT_BRAND : "belongs-to"
    PRODUCT }o--|| PRODUCT_CATEGORY : "belongs-to"
    PRODUCT }o--o{ PRODUCT_TYPE : "classified-as"
    PRODUCT ||--o{ ORDER_ITEM : "sold-in"
    PRODUCT ||--o{ REVIEWS : "reviewed-in"

    ORDERS ||--o{ ORDER_ITEM : "contains"
    ORDERS ||--o{ PAYMENT_TRANSACTION : "tracks"
    ORDERS ||--o{ REFUND : "may-have"
    ORDERS }o--|| USERS : "belongs-to"

    REVIEWS }o--|| USERS : "written-by"
    REVIEWS }o--|| PRODUCT : "reviews"
```

</details>

### 2. Data Ownership & Relationships (Plain English)

| Entity                        | Purpose                                                                                                               | Ownership                                                                      |
| ----------------------------- | --------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| **Users**                     | Customer accounts with authentication (email/password or OAuth). Supports 2FA with TOTP and backup codes.             | Root entity; owns Cart, Orders, Reviews, and auth tokens.                      |
| **Cart**                      | Temporary shopping cart. Supports both guest users (via sessionId) and authenticated users.                           | Owned by one User (optional for guests).                                       |
| **Cart Items**                | Individual items in a cart with quantity and price snapshots.                                                         | Belongs to one Cart.                                                           |
| **Products**                  | Catalog items with pricing, inventory, and metadata. Includes dimensions, weight, and SKU.                            | Organized by Category and Brand. Can have multiple Types.                      |
| **Product Images**            | Product photos with display ordering and primary image flag.                                                          | One-to-many relationship with Product.                                         |
| **Product Brand**             | Brand/manufacturer classification for products.                                                                       | Referenced by Products.                                                        |
| **Product Category**          | Product category/department.                                                                                          | Referenced by Products.                                                        |
| **Product Type**              | Product types (e.g., "Electronics", "Clothing"). Many-to-many junction with Product.                                  | Referenced via product_of_type junction table.                                 |
| **Orders**                    | Customer purchase orders with shipping/billing addresses and payment info. Supports guest checkout.                   | Owned by User (or guest email). Contains Order Items and Payment Transactions. |
| **Order Items**               | Snapshot of products at purchase time (preserves price, name, SKU at time of order).                                  | Belongs to one Order. References Product.                                      |
| **Payment Transactions**      | Payment processor records (Stripe, etc.) linked to Orders.                                                            | One-to-many relationship with Order.                                           |
| **Refunds**                   | Refund records with reason and Stripe refund ID for processing.                                                       | One-to-many relationship with Order.                                           |
| **Reviews**                   | Customer product reviews (1-5 stars, text comment, helpful votes). Includes verification flag for verified purchases. | One review per User-Product pair (unique constraint).                          |
| **Refresh Tokens**            | JWT refresh tokens (single-use, rotatable). Stores issuance, expiry, and revocation status.                           | One-to-many relationship with User.                                            |
| **Token Blacklist**           | Revoked access tokens for logout and token invalidation.                                                              | Stores JTI, email, and expiry for checking revoked tokens.                     |
| **Email Verification Tokens** | Email verification links (with expiry). Marked verified_at upon successful verification.                              | One-to-many relationship with User.                                            |
| **Password Reset Tokens**     | Password recovery links (with expiry and one-time-use flag).                                                          | One-to-many relationship with User.                                            |
| **Backup Codes**              | 2FA backup codes (hashed, one-time-use tracking).                                                                     | One-to-many relationship with User.                                            |

### 3. Key Design Patterns

#### **ACID Compliance**

- **Atomicity**: Transactions ensure cart-to-order conversion is all-or-nothing.
- **Consistency**: Foreign key constraints enforce referential integrity (e.g., Orders can't reference non-existent Users/Products).
- **Isolation**: Database isolation levels prevent race conditions (e.g., concurrent cart updates).
- **Durability**: PostgreSQL's WAL ensures data survives failures.

#### **Search & Indexing**

**Product Search**: JPA Specification-based filtering on Product name/description/category/type/brand

- **Strategic Indexes**: Common queries indexed (user_id, created_at).

#### **Security Patterns**

- **JWT Refresh Rotation**: Refresh tokens are single-use; new pairs issued on every refresh.
- **Token Revocation**: TokenBlacklist prevents use of revoked tokens.
- **Email/OAuth Hashing**: User email & OAuth IDs hashed for privacy & indexed for lookup.
- **2FA Backup Codes**: Hashed and marked as used to prevent replay attacks.

#### **Audit & Timestamps**

- **created_at / updated_at**: Tracks entity lifecycle for auditing.
- **issued_at / expiry_date**: Token lifecycle management.
- **verified_at / used_at**: Tracks security events (email verification, code usage).

---

## Troubleshooting (common issues)

- Docker missing or Docker daemon not running:

```bash
docker --version
sudo systemctl status docker
```

Install Docker manually if needed: https://docs.docker.com/get-docker/

- `docker compose` vs `docker-compose` errors:

```bash
docker compose version || docker-compose --version
```

On Debian/Ubuntu: `sudo apt-get install -y docker-compose-plugin`

- mkcert / HTTPS errors (certificate not trusted):

```bash
./scripts/setup-https.sh
mkcert -CAROOT
```

If browsers still don't trust the CA, import the CA manually and clear browser cache.

- Backend migrations failing:

```bash
docker compose logs -f backend
```

If migrations fail, inspect logs and, if needed, recreate DB containers:

```bash
docker compose down -v && docker compose up -d --build
```

- Port in use:

```bash
sudo lsof -i :3000
```

Stop the conflicting process or adjust ports in env/docker-compose.

## Developer commands & tests

- Repo test script: `./scripts/test-all.sh`

---

## RabbitMQ & Mailpit (Local testing)

- **RabbitMQ — credentials:** guest / guest (env vars: `RABBITMQ_USER` / `RABBITMQ_PASS`, see `./.env.local`).
- **RabbitMQ — AMQP:** host `localhost`, port `5672`.
- **RabbitMQ — Management UI:** http://localhost:15672 — sign in with the credentials above.
- **Mailpit — SMTP:** host `localhost`, port `1025`.
- **Mailpit — Web UI:** http://localhost:8025 — view captured emails here during testing.

## Extras, review questions

**Why are tokens not in memory?** This project stores short-lived access tokens in Secure, HttpOnly cookies rather than keeping them in JavaScript memory or localStorage. HttpOnly cookies cannot be read by client-side scripts, which greatly reduces the risk of token theft via XSS. When combined with `SameSite`/`Secure` cookie attributes, short access-token lifetimes, refresh-token rotation, and standard CSRF mitigations, this approach offers a stronger balance of security and usability for browser-based clients.

**Token rotation**
You can test this by setting `token.access.expiry-seconds=30` in application.properties(backend) and then
observe if it updates when logged in and fetching an authenticated endpoint, such as account page. Alternatively you can copy a valid refreshToken value manually and fetch a similar endpoint in an API testing tool (like Postman).
