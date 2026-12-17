# DigitalHub — Architecture (Increment 1)

## 1. Style: Modular Monolith

One deployable Spring Boot application, one PostgreSQL database, strict internal module
boundaries. Each business module owns its tables, entities and services; modules talk to
each other only through **service interfaces** (never repositories of other modules).
This keeps the option to extract a module (e.g. payments, delivery) into a microservice
later with minimal rework.

```
                        ┌────────────────────────────────────────────┐
                        │              REST API (v1)                  │
                        │   @RestController — thin, no business       │
                        │   logic; DTO validation only                │
                        └──────┬───────────┬───────────┬─────────────┘
        ┌─────────────────────┘           │           └───────────────┐
┌───────▼───────┐  ┌──────────▼─────────┐  ┌────────────▼───────────┐
│  identity     │  │  seller            │  │  catalog               │
│  (users/JWT)  │  │  (profiles/stores) │  │  (products/licenses)   │
├───────────────┤  ├────────────────────┤  ├────────────────────────┤
│  cart         │  │  commission       │  │  licensing              │
│               │  │  (policy)         │  │  (allocator)            │
├───────────────┴──┴────────────────────┴──┴────────────────────────┤
│  payment (SPI only in Increment 1 — providers pluggable)          │
└───────────────────────────────────────────────────────────────────┘
        │                    │                        │
   PostgreSQL 16        Redis (cache,         RabbitMQ (async events,
   (source of truth)    rate limits)          delivery retries) — Increment 2
```

## 2. Module boundaries (Increment 1)

| Module | Owns (tables) | Exposes (interfaces) |
|---|---|---|
| `shared` | — | security kernel, error handling, storage & crypto abstractions |
| `identity` | `users`, `roles`, `user_roles`, `refresh_tokens` | `AuthService` |
| `seller` | `seller_profiles`, `seller_verifications`, `stores` | `SellerService`, `StoreService` |
| `catalog` | `categories`, `products`, `product_images`, `digital_assets` | `ProductService`, `CategoryService`, `DigitalAssetService` |
| `cart` | `carts`, `cart_items` | `CartService` |
| `commission` | — (pure domain policy) | `CommissionPolicy` |
| `licensing` | `license_keys` (digital inventory) | `LicenseInventoryService`, `LicenseKeyAllocator` |
| `payment` | `payments`, `webhook_events` (tables created; entities in Increment 2) | `PaymentProvider` SPI |

Module boundary rule: cross-module calls go through service interfaces. One
documented aggregate exception: `licensing` references `catalog.Product`
(license keys are part of the product aggregate).

Financial tables (`commissions`, `seller_balances`, `seller_transactions`, `payouts`,
`refunds`, `download_entitlements`, `download_logs`, …) exist in the schema and are
consumed starting Increment 2.

## 3. Layering rules (enforced in review)

1. Controllers: bind/validate DTOs, call one service, map result. **No business logic.**
2. Services: `@Transactional`, business rules, exceptions from `shared.error`.
3. Repositories: Spring Data JPA only; no query logic beyond simple derived/native queries.
4. Entities never leave the module; DTOs (Java records) cross the API boundary.
5. No module imports another module's repository or entity package.

## 4. Architecture Decision Records (ADR)

- **ADR-001 Modular monolith, not microservices.** Team of 1–5, transactional
  consistency needed between order/commission/ledger. Revisit at >50 req/s or >8 devs.
- **ADR-002 Flyway is the single source of schema truth; Hibernate `ddl-auto=validate`.**
  No generated DDL in production. Migrations are reviewed artifacts.
- **ADR-003 Money = `BigDecimal` mapped to `numeric(12,2)` + ISO-4217 currency column.**
  Never floats. Rounding: `HALF_UP`, scale 2.
- **ADR-004 Enums = `varchar` + `CHECK` constraints** (not PG `ENUM` types): portable,
  Hibernate-validate friendly, adding values is trivial.
- **ADR-005 Auth = stateless JWT (HS256, 15 min) + rotating refresh tokens (SHA-256
  hashed at rest, reuse detection revokes the whole family).** Access token kept in
  memory by the SPA; refresh via `POST /api/v1/auth/refresh`. httpOnly-cookie mode is
  the hardening target (see §9).
- **ADR-006 License keys: AES-256-GCM ciphertext + SHA-256 dedup hash + partial unique
  index on `order_item_id`** — double allocation is impossible at DB level even under
  races; allocation uses `SELECT ... FOR UPDATE SKIP LOCKED`.
- **ADR-007 Financial ledger append-only**: `commissions` and `seller_transactions`
  reject `UPDATE`/`DELETE` via triggers. Corrections are new compensating entries.
- **ADR-008 Payment = provider-independent SPI (`PaymentProvider`).** No provider SDK
  in business code; providers are Spring beans selected by profile + registry. Verified
  provider facts in `docs/payment-research.md`. Checkout never trusts a frontend
  success page — only signed webhooks / server-side verification can move an order to
  `PAID` (enforced from Increment 2).
- **ADR-009 Private storage + HMAC-signed, time-limited URLs.** No permanent public
  URLs; entitlement checked before every download.
- **ADR-010 Seller product limits per subscription plan** (STARTER 10 / PRO 100 /
  BUSINESS 1000) enforced in service layer, rates & limits configurable.

## 5. Database

- PostgreSQL 14+ required (`gen_random_uuid()`, `timestamptz`, partial indexes).
- All PKs are UUIDs; `created_at`/`updated_at` on every business table.
- One customer order supports products from **multiple sellers**: `order_items` carries
  per-item `commission_rate_pct`, `commission_amount`, `seller_net_amount` snapshots —
  each seller's revenue and platform commission are computed and stored independently.
- Hot-path indexes: status+created_at composites, FK indexes, `lower(email)` unique,
  partial index on available license keys, unique `(provider, provider_event_id)` for
  webhook idempotency.

## 6. API surface (Increment 1)

OpenAPI live at `/swagger-ui.html`. Summary:

- `POST /api/v1/auth/register|login|refresh`, `GET /api/v1/users/me`
- `POST /api/v1/seller/apply`, `GET /api/v1/seller/me`, `POST/GET /api/v1/seller/stores`
- Seller products: `GET/POST /api/v1/seller/products`, `PATCH /{id}`, `POST /{id}/submit`,
  `POST /{id}/license-keys`, `GET /{id}/inventory`, `POST /{id}/assets`
- Public catalog: `GET /api/v1/categories`, `GET /api/v1/products` (filters, paging),
  `GET /api/v1/products/{id}`, `GET /api/v1/stores/{slug}/products`
- Cart: `GET /api/v1/cart`, `POST /api/v1/cart/items`, `PATCH/DELETE /api/v1/cart/items/{id}`, `DELETE /api/v1/cart`
- Admin: `GET /api/v1/admin/sellers`, `POST /api/v1/admin/sellers/{id}/approve|reject`,
  `GET /api/v1/admin/products`, `POST /api/v1/admin/products/{id}/approve|reject`

## 7. Frontend architecture (Angular 20)

- Standalone components, lazy routes (`loadComponent`/`loadChildren`), functional
  interceptors, signals for auth/cart state, reactive forms for inputs.
- Feature folders: `home`, `auth`, `catalog`, `cart`, `seller`, `admin`.
- Design system: CSS custom properties in `styles.scss` (dark premium theme, single
  accent gradient, ready for a light theme by swapping tokens).
- Loading / empty / error states on every data view.

## 8. Testing strategy

| Level | Tool | Covers |
|---|---|---|
| Unit | JUnit 5 + Mockito | commission math, license allocation, JWT lifecycle, auth lockout |
| Integration (Increment 2+) | Testcontainers (PostgreSQL) | checkout transaction, webhook idempotency, delivery |
| Frontend | Jasmine/Karma (increment 2+) | services, guards |

## 9. Accepted risks & hardening backlog (explicit)

1. Access token in browser memory + localStorage session helper → XSS impact
   mitigated by CSP headers planned for Increment 2; target httpOnly refresh cookie.
2. In-memory login rate limiter (per node) → move to Redis when scaled.
3. Uploaded files are quarantined (`antivirus_status=PENDING`); ClamAV scan hook is
   Increment 2. Deliverable download endpoints must refuse non-CLEAN assets.
4. Seller ID documents stored encrypted-at-rest is **not** yet implemented (roadmap:
  pgcrypto or volume-level encryption) — flagged for the security review.
5. Email verification flow (token by email) is not in Increment 1 — sender
  integration comes with notifications in Increment 2.
6. `AslanPaymentProvider` intentionally throws until a signed contract exists —
  see `docs/payment-research.md`.
