# DigitalHub — Multi-vendor digital products marketplace

> Working name **DigitalHub** (temporary — trademark/domain validation pending).
> Stack: **Java 21 · Spring Boot 3 · Angular 20 · PostgreSQL 16 · Redis · RabbitMQ · Docker**.
> Architecture: **Modular Monolith** (see `ARCHITECTURE.md`).

## Status — Increment 1 (Foundation)

This repository contains **Increment 1** of the delivery plan. The application is built
incrementally per the project rules — never all at once.

| Phase | Scope | Status |
|---|---|---|
| 1 — Architecture & schema | Full DB schema (30 tables), monorepo, infra, CI | **Done (this increment)** |
| 2 — Identity & sellers | Register/login/JWT/RBAC, brute-force lockout, seller application, admin verification, stores | **Done (this increment)** |
| 3 — Catalog | Categories, products CRUD, moderation queue, encrypted license inventory, digital asset upload | **Done (this increment)** |
| 3b — Cart | Multi-seller cart with price snapshots | **Done (this increment)** |
| Core engines | Commission policy, license allocator (race-safe), payment provider SPI | **Done (this increment)** |
| 4 — Shopping | Checkout, multi-vendor orders, provider payment integration | Increment 2 |
| 5 — Digital delivery | Entitlements, signed downloads, license reveal, email notifications | Increment 2 |
| 6 — Financials | Seller balances, ledger, payouts, refunds | Increment 3 |
| 7 — Administration & analytics | Admin dashboards, analytics, support | Increment 3 |
| 8 — Hardening & launch | Security tests, performance, beta | Increment 4 |

## Quickstart (Docker)

```bash
cp .env.example .env          # then edit: set real secrets (see comments inside)
docker compose up --build
```

- Frontend: http://localhost:8081
- Backend API: http://localhost:8080/api/v1
- Swagger UI: http://localhost:8080/swagger-ui.html
- RabbitMQ console: http://localhost:15672 (guest/guest — change in real deployments)

`docker compose up` also seeds the 6 platform categories and (if `INITIAL_ADMIN_*`
is set in `.env`) creates the initial admin account.

## Quickstart (local dev, no Docker)

```bash
# 1. PostgreSQL 16 running locally with db/user from .env
cd backend
JWT_SECRET=$(openssl rand -base64 32) \
LICENSE_ENCRYPTION_KEY=$(openssl rand -base64 32) \
SPRING_PROFILES_ACTIVE=dev \
mvn spring-boot:run

# 2. Frontend
cd frontend
npm install
npm start        # proxies /api -> localhost:8080, app on http://localhost:4200
```

## Run tests

```bash
cd backend && mvn verify        # unit tests (JUnit 5 + Mockito), no DB required
```

## Verification status (December 2026)

- Backend: `mvn verify` → **BUILD SUCCESS, 19/19 unit tests green**.
- Frontend: `ng build` → **production build complete** (24 lazy chunks, 0 errors).
- Environment tested: Java 21 (Temurin), Maven 3.9, Node 20/24, Angular 20.3.
- Full runtime smoke (Docker Compose stack with PostgreSQL) is the first task
  of Increment 2 acceptance on your machine.

## Repository layout

```
digitalhub/
├── backend/                     # Spring Boot 3 modular monolith (Java 21, Maven)
│   └── src/main/java/ma/digitalhub/
│       ├── shared/              # security, errors, storage, crypto, config
│       ├── identity/            # users, roles, JWT auth, refresh tokens
│       ├── seller/              # seller profiles, verification, stores
│       ├── catalog/             # categories, products, assets, license inventory
│       ├── cart/                # multi-seller shopping cart
│       ├── commission/          # commission calculation policy
│       ├── licensing/           # race-safe license allocation
│       └── payment/             # provider-independent payment SPI + providers
├── frontend/                    # Angular 20 standalone app (dark premium theme)
├── docs/
│   └── payment-research.md      # verified Morocco/international payment providers
├── nginx/                       # reverse proxy config
├── docker-compose.yml
└── .gitlab-ci.yml
```

## Key documents

- `ARCHITECTURE.md` — module boundaries, layering rules, ADRs.
- `docs/payment-research.md` — payment provider comparison **with verified sources**
  (Aslan, ChariPay, CMI, Payzone, YouCan Pay, Stripe, Tap, Paddle, PayPal).

## Security notes (Increment 1)

- BCrypt password hashing; account lockout after 5 failed logins (15 min).
- Stateless JWT (15 min access / 30-day rotating refresh tokens, reuse detection).
- RBAC: `CUSTOMER` / `SELLER` / `ADMIN` enforced server-side on every route.
- License keys encrypted at rest (AES-256-GCM) + SHA-256 dedup hash.
- `seller_transactions` and `commissions` are **append-only** (DB triggers).
- Webhook idempotency table (`webhook_events`) prepared for Increment 2.
- No secrets in code — everything via environment variables (`.env.example`).
- Known accepted risks & hardening backlog are listed in `ARCHITECTURE.md` §9.
