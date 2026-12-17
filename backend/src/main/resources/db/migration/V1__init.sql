-- ============================================================================
-- DigitalHub — V1 baseline schema (Increment 1)
-- PostgreSQL 14+ (gen_random_uuid, timestamptz, partial indexes, plpgsql)
--
-- Conventions (see ARCHITECTURE.md ADRs):
--   * UUID primary keys via gen_random_uuid()
--   * created_at / updated_at on every business table (UTC, app-managed)
--   * Enums = varchar + CHECK constraints (ADR-004)
--   * Money = numeric(12,2) + ISO-4217 currency char(3) (ADR-003)
--   * Financial ledger tables are append-only (triggers, ADR-007)
--   * License keys: AES-256-GCM ciphertext + SHA-256 dedup hash (ADR-006)
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. IDENTITY & ACCESS
-- ---------------------------------------------------------------------------

CREATE TABLE roles (
    id          smallint     PRIMARY KEY,              -- fixed IDs, stable seeding
    name        varchar(20)  NOT NULL UNIQUE,           -- CUSTOMER | SELLER | ADMIN
    description varchar(120),
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT roles_name_chk CHECK (name IN ('CUSTOMER', 'SELLER', 'ADMIN'))
);

CREATE TABLE users (
    id                    uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    email                 varchar(255) NOT NULL,
    password_hash         varchar(255) NOT NULL,
    full_name             varchar(120) NOT NULL,
    phone                 varchar(30),
    status                varchar(20)  NOT NULL DEFAULT 'ACTIVE',
    email_verified        boolean      NOT NULL DEFAULT false,
    locale                varchar(5)   NOT NULL DEFAULT 'en',
    failed_login_attempts smallint     NOT NULL DEFAULT 0,
    locked_until          timestamptz,
    last_login_at         timestamptz,
    created_at            timestamptz  NOT NULL DEFAULT now(),
    updated_at            timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT users_status_chk CHECK (status IN ('ACTIVE', 'SUSPENDED', 'BANNED')),
    CONSTRAINT users_email_fmt_chk CHECK (email ~* '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$')
);
CREATE UNIQUE INDEX users_email_lower_uk ON users (lower(email));
CREATE INDEX users_status_idx ON users (status);

CREATE TABLE user_roles (
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id    smallint    NOT NULL REFERENCES roles (id) ON DELETE RESTRICT,
    granted_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_tokens (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  char(64)    NOT NULL,                    -- SHA-256 hex of the raw token
    expires_at  timestamptz NOT NULL,
    revoked     boolean     NOT NULL DEFAULT false,
    replaced_by uuid        REFERENCES refresh_tokens (id) ON DELETE SET NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),
    updated_at  timestamptz NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX refresh_tokens_hash_uk ON refresh_tokens (token_hash);
CREATE INDEX refresh_tokens_user_idx ON refresh_tokens (user_id, revoked);

-- ---------------------------------------------------------------------------
-- 2. SELLERS & STORES
-- ---------------------------------------------------------------------------

CREATE TABLE seller_profiles (
    id                 uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id            uuid         NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,
    display_name       varchar(80)  NOT NULL,
    legal_name         varchar(160),
    id_type            varchar(20)  NOT NULL,
    id_number          varchar(80)  NOT NULL,
    country            varchar(2)   NOT NULL DEFAULT 'MA',
    tax_id             varchar(50),
    phone              varchar(30),
    status             varchar(20)  NOT NULL DEFAULT 'PENDING_REVIEW',
    rejection_reason   varchar(500),
    verified_at        timestamptz,
    subscription_plan  varchar(20)  NOT NULL DEFAULT 'STARTER',
    created_at         timestamptz  NOT NULL DEFAULT now(),
    updated_at         timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT seller_status_chk CHECK (status IN ('PENDING_REVIEW', 'VERIFIED', 'REJECTED', 'SUSPENDED')),
    CONSTRAINT seller_id_type_chk CHECK (id_type IN ('CIN', 'PASSPORT', 'ICE', 'TAX_ID', 'OTHER')),
    CONSTRAINT seller_plan_chk CHECK (subscription_plan IN ('STARTER', 'PRO', 'BUSINESS'))
);
CREATE INDEX seller_profiles_status_idx ON seller_profiles (status, created_at);

CREATE TABLE seller_verifications (
    id                uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    seller_profile_id uuid         NOT NULL REFERENCES seller_profiles (id) ON DELETE CASCADE,
    document_type     varchar(30)  NOT NULL,
    storage_key       varchar(300) NOT NULL,
    original_filename varchar(255) NOT NULL,
    mime_type         varchar(100) NOT NULL,
    bytes_size        bigint       NOT NULL,
    note              varchar(500),
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT seller_doc_type_chk CHECK (document_type IN
        ('ID_DOCUMENT', 'BUSINESS_REGISTRATION', 'TAX_CERTIFICATE', 'AUTHORIZATION_PROOF', 'OTHER'))
);
CREATE INDEX seller_verifications_profile_idx ON seller_verifications (seller_profile_id);

CREATE TABLE stores (
    id                uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    seller_profile_id uuid         NOT NULL REFERENCES seller_profiles (id) ON DELETE CASCADE,
    name              varchar(80)  NOT NULL,
    slug              varchar(90)  NOT NULL UNIQUE,
    tagline           varchar(160),
    description       varchar(2000),
    logo_storage_key  varchar(300),
    status            varchar(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT stores_status_chk CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    CONSTRAINT stores_slug_fmt_chk CHECK (slug ~ '^[a-z0-9]+(?:-[a-z0-9]+)*$')
);
CREATE INDEX stores_seller_idx ON stores (seller_profile_id);

-- ---------------------------------------------------------------------------
-- 3. CATALOG
-- ---------------------------------------------------------------------------

CREATE TABLE categories (
    id                   uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    parent_id            uuid          REFERENCES categories (id) ON DELETE SET NULL,
    slug                 varchar(90)   NOT NULL UNIQUE,
    name                 varchar(80)   NOT NULL,
    description          varchar(500),
    commission_rate_pct  numeric(5, 2) NOT NULL DEFAULT 15.00,   -- configurable (ADR-010)
    position             int           NOT NULL DEFAULT 0,
    is_active            boolean       NOT NULL DEFAULT true,
    created_at           timestamptz   NOT NULL DEFAULT now(),
    updated_at           timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT categories_rate_chk CHECK (commission_rate_pct >= 0 AND commission_rate_pct <= 50)
);

CREATE TABLE products (
    id               uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id         uuid          NOT NULL REFERENCES stores (id) ON DELETE CASCADE,
    category_id      uuid          NOT NULL REFERENCES categories (id) ON DELETE RESTRICT,
    title            varchar(160)  NOT NULL,
    slug             varchar(180)  NOT NULL,
    summary          varchar(300),
    description      varchar(5000) NOT NULL DEFAULT '',
    status           varchar(20)   NOT NULL DEFAULT 'DRAFT',
    rejection_reason varchar(500),
    price_amount     numeric(12, 2) NOT NULL,
    currency         char(3)       NOT NULL DEFAULT 'MAD',
    delivery_type    varchar(20)   NOT NULL,
    created_at       timestamptz   NOT NULL DEFAULT now(),
    updated_at       timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT products_status_chk CHECK (status IN
        ('DRAFT', 'PENDING_REVIEW', 'ACTIVE', 'REJECTED', 'DELISTED', 'ARCHIVED')),
    CONSTRAINT products_delivery_chk CHECK (delivery_type IN ('FILE', 'LICENSE_KEY')),
    CONSTRAINT products_price_chk CHECK (price_amount >= 0),
    CONSTRAINT products_currency_chk CHECK (currency ~ '^[A-Z]{3}$')
);
CREATE UNIQUE INDEX products_store_slug_uk ON products (store_id, slug);
CREATE INDEX products_status_created_idx ON products (status, created_at DESC);
CREATE INDEX products_category_idx ON products (category_id, status);
CREATE INDEX products_price_idx ON products (price_amount);
CREATE INDEX products_title_trgm_hint_idx ON products (lower(title));

CREATE TABLE product_images (
    id          uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id  uuid         NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    storage_key varchar(300) NOT NULL,
    alt         varchar(200),
    position    int          NOT NULL DEFAULT 0,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX product_images_product_idx ON product_images (product_id, position);

CREATE TABLE digital_assets (
    id                uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id        uuid         NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    asset_type        varchar(20)  NOT NULL,
    storage_key       varchar(300) NOT NULL,
    original_filename varchar(255) NOT NULL,
    mime_type         varchar(100) NOT NULL,
    bytes_size        bigint       NOT NULL,
    checksum_sha256   char(64)     NOT NULL,
    antivirus_status  varchar(20)  NOT NULL DEFAULT 'PENDING',
    created_at        timestamptz  NOT NULL DEFAULT now(),
    updated_at        timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT asset_type_chk CHECK (asset_type IN ('DELIVERABLE', 'PREVIEW')),
    CONSTRAINT asset_av_chk CHECK (antivirus_status IN ('PENDING', 'CLEAN', 'INFECTED'))
);
CREATE INDEX digital_assets_product_idx ON digital_assets (product_id, asset_type);

CREATE TABLE license_keys (
    id             uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id     uuid         NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    ciphertext     varchar(600) NOT NULL,                 -- AES-256-GCM, base64(iv||ct||tag)
    key_hash       char(64)     NOT NULL,                 -- SHA-256 for dedup, never the key itself
    cipher_version smallint     NOT NULL DEFAULT 1,
    status         varchar(20)  NOT NULL DEFAULT 'AVAILABLE',
    order_item_id  uuid,                                  -- FK added below (order_items)
    allocated_at   timestamptz,
    note           varchar(200),
    created_at     timestamptz  NOT NULL DEFAULT now(),
    updated_at     timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT license_status_chk CHECK (status IN ('AVAILABLE', 'RESERVED', 'SOLD', 'DISABLED'))
);
CREATE UNIQUE INDEX license_keys_dedup_uk ON license_keys (product_id, key_hash);
CREATE INDEX license_keys_available_idx ON license_keys (product_id, created_at)
    WHERE status = 'AVAILABLE';
-- THE anti-double-allocation backstop (ADR-006): one order item can hold one key max.
CREATE UNIQUE INDEX license_keys_order_item_uk ON license_keys (order_item_id)
    WHERE order_item_id IS NOT NULL;

-- ---------------------------------------------------------------------------
-- 4. CART
-- ---------------------------------------------------------------------------

CREATE TABLE carts (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status     varchar(20) NOT NULL DEFAULT 'ACTIVE',
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT carts_status_chk CHECK (status IN ('ACTIVE', 'CONVERTED', 'ABANDONED'))
);
CREATE UNIQUE INDEX carts_user_active_uk ON carts (user_id) WHERE status = 'ACTIVE';

CREATE TABLE cart_items (
    id                  uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    cart_id             uuid          NOT NULL REFERENCES carts (id) ON DELETE CASCADE,
    product_id          uuid          NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    quantity            int           NOT NULL DEFAULT 1,
    unit_price_snapshot numeric(12,2) NOT NULL,
    title_snapshot      varchar(160)  NOT NULL,
    created_at          timestamptz   NOT NULL DEFAULT now(),
    updated_at          timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT cart_items_qty_chk CHECK (quantity > 0 AND quantity <= 10)
);
CREATE UNIQUE INDEX cart_items_unique_uk ON cart_items (cart_id, product_id);

-- ---------------------------------------------------------------------------
-- 5. ORDERS (multi-seller: one order, one payment, many sellers)
-- ---------------------------------------------------------------------------

CREATE TABLE orders (
    id              uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number    varchar(20)   NOT NULL UNIQUE,
    customer_id     uuid          NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    status          varchar(20)   NOT NULL DEFAULT 'PENDING_PAYMENT',
    currency        char(3)       NOT NULL DEFAULT 'MAD',
    items_subtotal  numeric(12,2) NOT NULL DEFAULT 0,
    discount_amount numeric(12,2) NOT NULL DEFAULT 0,
    total_amount    numeric(12,2) NOT NULL DEFAULT 0,
    coupon_id       uuid,                                   -- FK added below (coupons)
    idempotency_key varchar(64)   NOT NULL UNIQUE,         -- checkout idempotency
    placed_at      timestamptz,
    paid_at         timestamptz,
    cancelled_at    timestamptz,
    created_at      timestamptz   NOT NULL DEFAULT now(),
    updated_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT orders_status_chk CHECK (status IN
        ('PENDING_PAYMENT', 'PAID', 'FAILED', 'CANCELLED', 'REFUNDED', 'PARTIALLY_REFUNDED'))
);
CREATE INDEX orders_customer_idx ON orders (customer_id, created_at DESC);
CREATE INDEX orders_status_idx ON orders (status);

CREATE TABLE order_items (
    id                   uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id             uuid          NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id           uuid          NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    store_id             uuid          NOT NULL REFERENCES stores (id) ON DELETE RESTRICT,
    seller_profile_id    uuid          NOT NULL REFERENCES seller_profiles (id) ON DELETE RESTRICT,
    title_snapshot       varchar(160)  NOT NULL,
    unit_price           numeric(12,2) NOT NULL,
    quantity             int           NOT NULL DEFAULT 1,
    gross_amount         numeric(12,2) NOT NULL,
    commission_rate_pct  numeric(5,2)  NOT NULL,
    commission_amount    numeric(12,2) NOT NULL,
    seller_net_amount    numeric(12,2) NOT NULL,
    delivery_type        varchar(20)   NOT NULL,
    delivery_status      varchar(20)   NOT NULL DEFAULT 'PENDING',
    created_at           timestamptz   NOT NULL DEFAULT now(),
    updated_at           timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT order_items_delivery_type_chk CHECK (delivery_type IN ('FILE', 'LICENSE_KEY')),
    CONSTRAINT order_items_delivery_status_chk CHECK (delivery_status IN
        ('PENDING', 'DELIVERED', 'FAILED', 'REFUNDED')),
    CONSTRAINT order_items_qty_chk CHECK (quantity > 0)
);
CREATE UNIQUE INDEX order_items_product_uk ON order_items (order_id, product_id);
CREATE INDEX order_items_seller_idx ON order_items (seller_profile_id, created_at DESC);
CREATE INDEX order_items_order_idx ON order_items (order_id);

-- FK declared after table creation to avoid forward dependency
ALTER TABLE license_keys
    ADD CONSTRAINT license_keys_order_item_fk
    FOREIGN KEY (order_item_id) REFERENCES order_items (id) ON DELETE RESTRICT;

-- ---------------------------------------------------------------------------
-- 6. PAYMENTS (provider-independent core; providers plugged via SPI ADR-008)
-- ---------------------------------------------------------------------------

CREATE TABLE payments (
    id                 uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id           uuid          NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    provider           varchar(20)   NOT NULL,
    provider_reference varchar(120),
    status             varchar(20)   NOT NULL DEFAULT 'CREATED',
    amount             numeric(12,2) NOT NULL,
    currency           char(3)       NOT NULL,
    idempotency_key    varchar(64)   NOT NULL UNIQUE,
    failure_reason     varchar(300),
    raw_last_event     jsonb,
    paid_at            timestamptz,
    created_at         timestamptz   NOT NULL DEFAULT now(),
    updated_at         timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT payments_provider_chk CHECK (provider IN ('ASLAN', 'STRIPE', 'PADDLE', 'TEST')),
    CONSTRAINT payments_status_chk CHECK (status IN
        ('CREATED', 'PENDING', 'SUCCEEDED', 'FAILED', 'CANCELLED'))
);
CREATE INDEX payments_order_idx ON payments (order_id);
CREATE INDEX payments_status_idx ON payments (status, created_at DESC);

CREATE TABLE webhook_events (
    id                uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    provider          varchar(20) NOT NULL,
    provider_event_id varchar(120) NOT NULL,
    event_type        varchar(60) NOT NULL,
    payload           jsonb       NOT NULL,
    signature_valid   boolean     NOT NULL DEFAULT false,
    status            varchar(20) NOT NULL DEFAULT 'RECEIVED',
    error             varchar(300),
    received_at       timestamptz NOT NULL DEFAULT now(),
    processed_at       timestamptz,
    created_at        timestamptz NOT NULL DEFAULT now(),
    updated_at        timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT webhook_status_chk CHECK (status IN ('RECEIVED', 'PROCESSED', 'ERROR', 'IGNORED'))
);
-- Idempotent webhook processing: same provider event can never be applied twice.
CREATE UNIQUE INDEX webhook_events_provider_event_uk ON webhook_events (provider, provider_event_id);

-- ---------------------------------------------------------------------------
-- 7. FINANCIAL LEDGER (append-only — ADR-007)
-- ---------------------------------------------------------------------------

CREATE TABLE commissions (
    id                uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_item_id     uuid          NOT NULL UNIQUE REFERENCES order_items (id) ON DELETE RESTRICT,
    order_id          uuid          NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    seller_profile_id uuid          NOT NULL REFERENCES seller_profiles (id) ON DELETE RESTRICT,
    gross_amount      numeric(12,2) NOT NULL,
    rate_pct          numeric(5,2)  NOT NULL,
    commission_amount numeric(12,2) NOT NULL,
    seller_net_amount numeric(12,2) NOT NULL,
    currency          char(3)       NOT NULL DEFAULT 'MAD',
    created_at        timestamptz   NOT NULL DEFAULT now()
);
CREATE INDEX commissions_seller_idx ON commissions (seller_profile_id, created_at DESC);

CREATE TABLE refunds (
    id              uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id      uuid          NOT NULL REFERENCES payments (id) ON DELETE RESTRICT,
    order_item_id   uuid          REFERENCES order_items (id) ON DELETE RESTRICT,  -- NULL = full order
    amount          numeric(12,2) NOT NULL,
    reason          varchar(500),
    status          varchar(20)   NOT NULL DEFAULT 'REQUESTED',
    operator_user_id uuid         REFERENCES users (id) ON DELETE SET NULL,
    processed_at    timestamptz,
    created_at      timestamptz   NOT NULL DEFAULT now(),
    updated_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT refunds_status_chk CHECK (status IN
        ('REQUESTED', 'APPROVED', 'PROCESSED', 'REJECTED')),
    CONSTRAINT refunds_amount_chk CHECK (amount > 0)
);
CREATE INDEX refunds_payment_idx ON refunds (payment_id);

CREATE TABLE seller_balances (
    seller_profile_id       uuid          PRIMARY KEY
        REFERENCES seller_profiles (id) ON DELETE CASCADE,
    currency               char(3)       NOT NULL DEFAULT 'MAD',
    available_amount       numeric(14,2) NOT NULL DEFAULT 0,
    pending_amount         numeric(14,2) NOT NULL DEFAULT 0,
    lifetime_gross_sales   numeric(14,2) NOT NULL DEFAULT 0,
    lifetime_commission    numeric(14,2) NOT NULL DEFAULT 0,
    lifetime_payouts       numeric(14,2) NOT NULL DEFAULT 0,
    updated_at             timestamptz   NOT NULL DEFAULT now()
);

CREATE TABLE seller_transactions (
    id                uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    seller_profile_id uuid          NOT NULL REFERENCES seller_profiles (id) ON DELETE CASCADE,
    tx_type           varchar(20)   NOT NULL,
    order_item_id     uuid          REFERENCES order_items (id) ON DELETE SET NULL,
    payout_id         uuid,                                     -- FK added below (payouts)
    amount            numeric(14,2) NOT NULL,                   -- signed: + credit, - debit
    balance_after     numeric(14,2) NOT NULL,
    reference         varchar(120),
    created_at        timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT seller_tx_type_chk CHECK (tx_type IN
        ('SALE_CREDIT', 'REFUND_DEBIT', 'PAYOUT_DEBIT', 'ADJUSTMENT'))
);
CREATE INDEX seller_transactions_seller_idx ON seller_transactions (seller_profile_id, created_at DESC);

CREATE TABLE payouts (
    id                uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    seller_profile_id uuid          NOT NULL REFERENCES seller_profiles (id) ON DELETE CASCADE,
    amount            numeric(12,2) NOT NULL,
    currency          char(3)       NOT NULL DEFAULT 'MAD',
    method            varchar(20)   NOT NULL DEFAULT 'BANK_TRANSFER',
    status            varchar(20)   NOT NULL DEFAULT 'REQUESTED',
    bank_reference    varchar(120),
    note              varchar(300),
    requested_at      timestamptz   NOT NULL DEFAULT now(),
    processed_at      timestamptz,
    created_at        timestamptz   NOT NULL DEFAULT now(),
    updated_at        timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT payouts_method_chk CHECK (method IN ('BANK_TRANSFER', 'CASH_PLUS', 'PAYONEER')),
    CONSTRAINT payouts_status_chk CHECK (status IN
        ('REQUESTED', 'IN_REVIEW', 'PROCESSING', 'PAID', 'REJECTED', 'FAILED')),
    CONSTRAINT payouts_amount_chk CHECK (amount > 0)
);
CREATE INDEX payouts_seller_idx ON payouts (seller_profile_id, created_at DESC);

ALTER TABLE seller_transactions
    ADD CONSTRAINT seller_transactions_payout_fk
    FOREIGN KEY (payout_id) REFERENCES payouts (id) ON DELETE RESTRICT;

-- Append-only enforcement for the financial ledger (ADR-007)
CREATE OR REPLACE FUNCTION forbid_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'table % is append-only: UPDATE/DELETE forbidden (use compensating entries)',
        TG_TABLE_NAME;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER commissions_append_only
    BEFORE UPDATE OR DELETE ON commissions
    FOR EACH ROW EXECUTE FUNCTION forbid_mutation();

CREATE TRIGGER seller_transactions_append_only
    BEFORE UPDATE OR DELETE ON seller_transactions
    FOR EACH ROW EXECUTE FUNCTION forbid_mutation();

-- ---------------------------------------------------------------------------
-- 8. DIGITAL DELIVERY (entitlements — Increment 2 runtime, schema ready)
-- ---------------------------------------------------------------------------

CREATE TABLE download_entitlements (
    id             uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    order_item_id uuid        NOT NULL UNIQUE REFERENCES order_items (id) ON DELETE CASCADE,
    customer_id    uuid        NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    product_id     uuid        NOT NULL REFERENCES products (id) ON DELETE RESTRICT,
    delivery_type  varchar(20) NOT NULL,
    license_key_id uuid        UNIQUE REFERENCES license_keys (id) ON DELETE RESTRICT,
    max_downloads  int         NOT NULL DEFAULT 5,
    downloads_used int         NOT NULL DEFAULT 0,
    expires_at     timestamptz,
    status         varchar(20) NOT NULL DEFAULT 'ACTIVE',
    created_at     timestamptz NOT NULL DEFAULT now(),
    updated_at     timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT entitlement_status_chk CHECK (status IN ('ACTIVE', 'EXPIRED', 'REVOKED')),
    CONSTRAINT entitlement_delivery_chk CHECK (delivery_type IN ('FILE', 'LICENSE_KEY'))
);
CREATE INDEX entitlements_customer_idx ON download_entitlements (customer_id, created_at DESC);

CREATE TABLE download_logs (
    id             uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    entitlement_id uuid        NOT NULL REFERENCES download_entitlements (id) ON DELETE CASCADE,
    license_key_id uuid        REFERENCES license_keys (id) ON DELETE SET NULL,
    ip_address     inet,
    user_agent     varchar(300),
    success        boolean     NOT NULL DEFAULT true,
    created_at     timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX download_logs_entitlement_idx ON download_logs (entitlement_id, created_at DESC);

-- ---------------------------------------------------------------------------
-- 9. REVIEWS, COUPONS, NOTIFICATIONS, SUPPORT, AUDIT
-- ---------------------------------------------------------------------------

CREATE TABLE reviews (
    id                uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id        uuid          NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    customer_id       uuid          NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    order_item_id     uuid          REFERENCES order_items (id) ON DELETE SET NULL,
    rating            smallint      NOT NULL,
    title             varchar(120),
    body              varchar(2000),
    verified_purchase boolean       NOT NULL DEFAULT false,
    status            varchar(20)   NOT NULL DEFAULT 'PENDING',
    created_at        timestamptz   NOT NULL DEFAULT now(),
    updated_at        timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT reviews_rating_chk CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT reviews_status_chk CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);
CREATE UNIQUE INDEX reviews_product_customer_uk ON reviews (product_id, customer_id);
CREATE INDEX reviews_product_idx ON reviews (product_id, status, created_at DESC);

CREATE TABLE coupons (
    id                uuid          PRIMARY KEY DEFAULT gen_random_uuid(),
    code              varchar(30)   NOT NULL UNIQUE,
    discount_type     varchar(10)   NOT NULL,
    discount_value    numeric(12,2) NOT NULL,
    max_redemptions   int,
    redeemed_count    int           NOT NULL DEFAULT 0,
    min_order_amount  numeric(12,2) NOT NULL DEFAULT 0,
    valid_from        timestamptz   NOT NULL DEFAULT now(),
    valid_until       timestamptz,
    store_id          uuid          REFERENCES stores (id) ON DELETE CASCADE,  -- NULL = platform-wide
    is_active         boolean       NOT NULL DEFAULT true,
    created_at        timestamptz   NOT NULL DEFAULT now(),
    updated_at        timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT coupons_type_chk CHECK (discount_type IN ('PERCENT', 'FIXED')),
    CONSTRAINT coupons_value_chk CHECK (discount_value > 0)
);

ALTER TABLE orders
    ADD CONSTRAINT orders_coupon_fk
    FOREIGN KEY (coupon_id) REFERENCES coupons (id) ON DELETE SET NULL;

CREATE TABLE notifications (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type       varchar(40) NOT NULL,
    title      varchar(160) NOT NULL,
    body       varchar(1000),
    read_at    timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX notifications_user_idx ON notifications (user_id, created_at DESC);

CREATE TABLE support_tickets (
    id               uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id          uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    order_id         uuid        REFERENCES orders (id) ON DELETE SET NULL,
    subject          varchar(200) NOT NULL,
    status           varchar(20) NOT NULL DEFAULT 'OPEN',
    priority         varchar(10) NOT NULL DEFAULT 'NORMAL',
    assigned_admin_id uuid       REFERENCES users (id) ON DELETE SET NULL,
    created_at       timestamptz NOT NULL DEFAULT now(),
    updated_at       timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ticket_status_chk CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED')),
    CONSTRAINT ticket_prio_chk CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT'))
);
CREATE INDEX support_tickets_status_idx ON support_tickets (status, created_at DESC);

CREATE TABLE support_ticket_messages (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_id     uuid         NOT NULL REFERENCES support_tickets (id) ON DELETE CASCADE,
    sender_user_id uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    body          varchar(3000) NOT NULL,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX ticket_messages_ticket_idx ON support_ticket_messages (ticket_id, created_at);

CREATE TABLE audit_logs (
    id            uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id uuid        REFERENCES users (id) ON DELETE SET NULL,
    action        varchar(60) NOT NULL,
    entity_type   varchar(60) NOT NULL,
    entity_id     uuid,
    before_state  jsonb,
    after_state   jsonb,
    ip_address    inet,
    user_agent    varchar(300),
    created_at    timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX audit_logs_entity_idx ON audit_logs (entity_type, entity_id, created_at DESC);
CREATE INDEX audit_logs_actor_idx ON audit_logs (actor_user_id, created_at DESC);

-- ---------------------------------------------------------------------------
-- 10. SEED DATA (idempotent)
-- ---------------------------------------------------------------------------

INSERT INTO roles (id, name, description) VALUES
    (10, 'CUSTOMER', 'Buyer account'),
    (20, 'SELLER',   'Verified seller'),
    (30, 'ADMIN',    'Platform administrator')
ON CONFLICT (id) DO NOTHING;

INSERT INTO categories (slug, name, description, commission_rate_pct, position) VALUES
    ('software-licenses',  'Software Licenses',  'Windows, Office, antivirus and professional software licenses', 10.00, 1),
    ('gaming',             'Gaming Products',   'Game keys, gift cards and digital gaming content',               8.00, 2),
    ('ebooks-templates',   'E-books & Templates','PDFs, Notion, Excel, CV templates and design resources',      15.00, 3),
    ('online-courses',     'Online Courses',    'Programming and professional video training',                   15.00, 4),
    ('ai-tools',           'AI Tools & Prompts','Prompts, workflows, automation templates and agents',          15.00, 5),
    ('digital-subscriptions', 'Digital Subscriptions', 'Authorized software subscriptions and memberships',   10.00, 6)
ON CONFLICT (slug) DO NOTHING;
