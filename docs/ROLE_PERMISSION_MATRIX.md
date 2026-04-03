# Role and Permission Matrix

This matrix defines least-privilege access for core platform roles.

## Role Definitions

- USER: Standard customer account.
- SALES: Customer-facing sales and order-assist operations.
- SUPPORT: Customer support operations (account/order support, no catalog publishing).
- ADMIN: Full operational management.
- SUPER_ADMIN: Platform governance and admin lifecycle control.

## Capability Matrix

| Capability                                  | USER | SALES | SUPPORT | ADMIN | SUPER_ADMIN |
| ------------------------------------------- | ---: | ----: | ------: | ----: | ----------: |
| Browse catalog, search, cart, checkout      |   ✅ |    ✅ |      ✅ |    ✅ |          ✅ |
| Submit review and vote helpfulness          |   ✅ |    ✅ |      ✅ |    ✅ |          ✅ |
| View own account and own orders             |   ✅ |    ✅ |      ✅ |    ✅ |          ✅ |
| View all orders                             |   ❌ |    ✅ |      ✅ |    ✅ |          ✅ |
| Update shipping status and tracking         |   ❌ |    ✅ |      ✅ |    ✅ |          ✅ |
| Process refunds                             |   ❌ |    ✅ |      ✅ |    ✅ |          ✅ |
| Manage products (create/update/delete)      |   ❌ |    ❌ |      ❌ |    ✅ |          ✅ |
| Manage categories/brands/types (write)      |   ❌ |    ❌ |      ❌ |    ✅ |          ✅ |
| Bulk upload products (JSON/CSV)             |   ❌ |    ❌ |      ❌ |    ✅ |          ✅ |
| Review moderation (approve/reject/delete)   |   ❌ |    ❌ |      ✅ |    ✅ |          ✅ |
| Manage users (enable/disable, role updates) |   ❌ |    ❌ |      ❌ |    ✅ |          ✅ |
| Promote/demote admins                       |   ❌ |    ❌ |      ❌ |    ❌ |          ✅ |
| View admin audit logs                       |   ❌ |    ❌ |      ❌ |    ✅ |          ✅ |

## Security Constraints

- Admin-area access requires 2FA enabled.
- Principle of least privilege applies to all role assignments.
- All role changes and privileged actions must be audit logged.
- Production deployments should avoid direct role edits outside approved admin workflows.

## Current Enforcement Baseline

- ADMIN-only enforcement is active for:
  - Product taxonomy writes (`POST`, `PATCH`, `DELETE`) for Category/Brand/ProductType.
  - Product create/update/delete operations.
  - Admin user lifecycle operations inherited from `/api/admin/users/**` class-level policy.
- Mixed operational enforcement is active for:
  - `/api/admin/orders/**` with `ADMIN | SALES | SUPPORT` read/support access and ADMIN-only sensitive writes.
  - `/api/admin/reviews/**` with `ADMIN | SUPPORT` moderation access.
  - Order status/tracking operations with `ADMIN | SALES | SUPPORT`.
  - Category/Brand/ProductType write endpoints (`POST`, `PATCH`, `DELETE`).
- Public read access is allowed for:
  - `GET /api/categories/**`
  - `GET /api/brands/**`
  - `GET /api/product-types/**`

Role assignment baseline:

- Operational role assignment via admin workflows is constrained to `USER`, `SALES`, and `SUPPORT` for non-admin targets.
