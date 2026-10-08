-- =============================================================================
-- V1__initial_schema.sql
-- PostgreSQL DDL migrated from Liquibase changelogs
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/00000000000000_initial_schema.xml
-- -----------------------------------------------------------------------------
CREATE SEQUENCE IF NOT EXISTS sequence_generator START WITH 1050 INCREMENT BY 50;


-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226062634_added_entity_ProductCategory.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product_category (
    id bigint NOT NULL PRIMARY KEY,
    name varchar(255) NOT NULL,
    status varchar(255) NOT NULL,
    CONSTRAINT ux_product_category__name UNIQUE (name)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226062734_added_entity_Product.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product (
    id bigint NOT NULL PRIMARY KEY,
    code varchar(255) NOT NULL,
    name varchar(255) NOT NULL,
    price decimal(21,2) NOT NULL,
    status varchar(255) NOT NULL,
    category_id bigint NOT NULL,
    CONSTRAINT ux_product__code UNIQUE (code)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226062834_added_entity_Store.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS store (
    id bigint NOT NULL PRIMARY KEY,
    name varchar(255) NOT NULL,
    address varchar(255),
    phone varchar(255),
    status varchar(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT ux_store__name UNIQUE (name)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226062934_added_entity_UserAccount.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_account (
    id bigint NOT NULL PRIMARY KEY,
    email varchar(255) NOT NULL,
    password_hash varchar(255) NOT NULL,
    name varchar(255) NOT NULL,
    role varchar(255) NOT NULL,
    status varchar(255) NOT NULL,
    email_verified boolean NOT NULL,
    created_at TIMESTAMP NOT NULL,
    store_id bigint,
    CONSTRAINT ux_user_account__email UNIQUE (email)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063034_added_entity_RefreshToken.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS refresh_token (
    id bigint NOT NULL PRIMARY KEY,
    token_hash varchar(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP,
    user_id bigint NOT NULL,
    CONSTRAINT ux_refresh_token__token_hash UNIQUE (token_hash)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063134_added_entity_OtpVerification.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS otp_verification (
    id bigint NOT NULL PRIMARY KEY,
    email varchar(255) NOT NULL,
    name varchar(255) NOT NULL,
    password_hash varchar(255) NOT NULL,
    otp_hash varchar(255) NOT NULL,
    attempts integer NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    consumed_at TIMESTAMP
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063234_added_entity_MembershipTier.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS membership_tier (
    id bigint NOT NULL PRIMARY KEY,
    name varchar(255) NOT NULL,
    rank_order integer NOT NULL,
    threshold decimal(21,2) NOT NULL,
    point_multiplier decimal(21,2) NOT NULL,
    evaluation_months integer NOT NULL,
    benefits varchar(255),
    is_active boolean NOT NULL,
    version bigint,
    CONSTRAINT ux_membership_tier__name UNIQUE (name),
    CONSTRAINT ux_membership_tier__rank_order UNIQUE (rank_order)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063334_added_entity_Member.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS member (
    id bigint NOT NULL PRIMARY KEY,
    qr_code varchar(255) NOT NULL,
    tier_changed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    user_id bigint NOT NULL,
    tier_id bigint NOT NULL,
    CONSTRAINT ux_member__qr_code UNIQUE (qr_code),
    CONSTRAINT ux_member__user_id UNIQUE (user_id)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063434_added_entity_TierHistory.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tier_history (
    id bigint NOT NULL PRIMARY KEY,
    reason varchar(255) NOT NULL,
    period_spending decimal(21,2) NOT NULL,
    changed_at TIMESTAMP NOT NULL,
    member_id bigint NOT NULL,
    from_tier_id bigint,
    to_tier_id bigint NOT NULL
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063534_added_entity_Wallet.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS wallet (
    id bigint NOT NULL PRIMARY KEY,
    balance_cache integer NOT NULL,
    version bigint,
    updated_at TIMESTAMP NOT NULL,
    member_id bigint NOT NULL,
    CONSTRAINT ux_wallet__member_id UNIQUE (member_id)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063634_added_entity_Reward.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reward (
    id bigint NOT NULL PRIMARY KEY,
    name varchar(255) NOT NULL,
    discount_type varchar(255) NOT NULL,
    discount_value decimal(21,2) NOT NULL,
    min_invoice_amount decimal(21,2),
    points_required integer NOT NULL,
    stock_quantity integer NOT NULL,
    validity_days integer NOT NULL,
    status varchar(255) NOT NULL,
    version bigint,
    CONSTRAINT ux_reward__name UNIQUE (name)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063734_added_entity_Voucher.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS voucher (
    id bigint NOT NULL PRIMARY KEY,
    code UUID NOT NULL,
    discount_type varchar(255) NOT NULL,
    discount_value decimal(21,2) NOT NULL,
    min_invoice_amount decimal(21,2),
    status varchar(255) NOT NULL,
    issued_at TIMESTAMP NOT NULL,
    expiry_date TIMESTAMP NOT NULL,
    idempotency_key varchar(255),
    locked_at TIMESTAMP,
    lock_expires_at TIMESTAMP,
    used_at TIMESTAMP,
    reward_id bigint NOT NULL,
    member_id bigint NOT NULL,
    invoice_id bigint,
    cancelled_by_id bigint,
    CONSTRAINT ux_voucher__code UNIQUE (code)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063834_added_entity_Invoice.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS invoice (
    id bigint NOT NULL PRIMARY KEY,
    invoice_no varchar(255) NOT NULL,
    status varchar(255) NOT NULL,
    gross_total decimal(21,2) NOT NULL,
    discount_amount decimal(21,2),
    total decimal(21,2) NOT NULL,
    multiplier_snapshot decimal(21,2),
    created_at TIMESTAMP NOT NULL,
    paid_at TIMESTAMP,
    member_id bigint NOT NULL,
    store_id bigint NOT NULL,
    cashier_id bigint NOT NULL,
    CONSTRAINT ux_invoice__invoice_no UNIQUE (invoice_no)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063934_added_entity_InvoiceItem.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS invoice_item (
    id bigint NOT NULL PRIMARY KEY,
    product_name varchar(255) NOT NULL,
    category_name varchar(255) NOT NULL,
    unit_price decimal(21,2) NOT NULL,
    quantity integer NOT NULL,
    line_total decimal(21,2) NOT NULL,
    invoice_id bigint NOT NULL,
    product_id bigint NOT NULL
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064034_added_entity_EarningRule.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS earning_rule (
    id bigint NOT NULL PRIMARY KEY,
    name varchar(255) NOT NULL,
    amount_per_point decimal(21,2) NOT NULL,
    time_from ${timeType},
    time_to ${timeType},
    valid_from date,
    valid_to date,
    status varchar(255) NOT NULL,
    version bigint,
    category_id bigint
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064134_added_entity_InvoiceRuleHit.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS invoice_rule_hit (
    id bigint NOT NULL PRIMARY KEY,
    matched_amount decimal(21,2) NOT NULL,
    raw_points decimal(21,2) NOT NULL,
    invoice_id bigint NOT NULL,
    rule_id bigint NOT NULL
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064234_added_entity_Ledger.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ledger (
    id bigint NOT NULL PRIMARY KEY,
    entry_type varchar(255) NOT NULL,
    points_delta integer NOT NULL,
    expires_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    wallet_id bigint NOT NULL,
    invoice_id bigint,
    voucher_id bigint,
    reference_ledger_id bigint
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064334_added_entity_LedgerAllocation.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ledger_allocation (
    id bigint NOT NULL PRIMARY KEY,
    points integer NOT NULL,
    spend_ledger_id bigint,
    earn_ledger_id bigint
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064434_added_entity_AuditLog.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_log (
    id bigint NOT NULL PRIMARY KEY,
    action varchar(255) NOT NULL,
    reason varchar(255),
    entity_type varchar(255) NOT NULL,
    entity_id bigint NOT NULL,
    old_value TEXT,
    new_value TEXT,
    created_at TIMESTAMP NOT NULL,
    actor_id bigint
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064534_added_entity_SystemConfig.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS system_config (
    id bigint NOT NULL PRIMARY KEY,
    config_key varchar(255) NOT NULL,
    config_value varchar(255) NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    updated_by_id bigint,
    CONSTRAINT ux_system_config__config_key UNIQUE (config_key)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064634_added_entity_IdempotencyKey.xml
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS idempotency_key (
    id bigint NOT NULL PRIMARY KEY,
    id_key varchar(255) NOT NULL,
    response_snapshot TEXT,
    created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    member_id bigint NOT NULL,
    CONSTRAINT ux_idempotency_key__id_key UNIQUE (id_key)
);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226062734_added_entity_constraints_Product.xml
-- -----------------------------------------------------------------------------
ALTER TABLE product ADD CONSTRAINT fk_product__category_id FOREIGN KEY (category_id) REFERENCES product_category (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226062934_added_entity_constraints_UserAccount.xml
-- -----------------------------------------------------------------------------
ALTER TABLE user_account ADD CONSTRAINT fk_user_account__store_id FOREIGN KEY (store_id) REFERENCES store (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063034_added_entity_constraints_RefreshToken.xml
-- -----------------------------------------------------------------------------
ALTER TABLE refresh_token ADD CONSTRAINT fk_refresh_token__user_id FOREIGN KEY (user_id) REFERENCES user_account (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063334_added_entity_constraints_Member.xml
-- -----------------------------------------------------------------------------
ALTER TABLE member ADD CONSTRAINT fk_member__user_id FOREIGN KEY (user_id) REFERENCES user_account (id);

ALTER TABLE member ADD CONSTRAINT fk_member__tier_id FOREIGN KEY (tier_id) REFERENCES membership_tier (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063434_added_entity_constraints_TierHistory.xml
-- -----------------------------------------------------------------------------
ALTER TABLE tier_history ADD CONSTRAINT fk_tier_history__member_id FOREIGN KEY (member_id) REFERENCES member (id);

ALTER TABLE tier_history ADD CONSTRAINT fk_tier_history__from_tier_id FOREIGN KEY (from_tier_id) REFERENCES membership_tier (id);

ALTER TABLE tier_history ADD CONSTRAINT fk_tier_history__to_tier_id FOREIGN KEY (to_tier_id) REFERENCES membership_tier (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063534_added_entity_constraints_Wallet.xml
-- -----------------------------------------------------------------------------
ALTER TABLE wallet ADD CONSTRAINT fk_wallet__member_id FOREIGN KEY (member_id) REFERENCES member (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063734_added_entity_constraints_Voucher.xml
-- -----------------------------------------------------------------------------
ALTER TABLE voucher ADD CONSTRAINT fk_voucher__reward_id FOREIGN KEY (reward_id) REFERENCES reward (id);

ALTER TABLE voucher ADD CONSTRAINT fk_voucher__member_id FOREIGN KEY (member_id) REFERENCES member (id);

ALTER TABLE voucher ADD CONSTRAINT fk_voucher__invoice_id FOREIGN KEY (invoice_id) REFERENCES invoice (id);

ALTER TABLE voucher ADD CONSTRAINT fk_voucher__cancelled_by_id FOREIGN KEY (cancelled_by_id) REFERENCES user_account (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063834_added_entity_constraints_Invoice.xml
-- -----------------------------------------------------------------------------
ALTER TABLE invoice ADD CONSTRAINT fk_invoice__member_id FOREIGN KEY (member_id) REFERENCES member (id);

ALTER TABLE invoice ADD CONSTRAINT fk_invoice__store_id FOREIGN KEY (store_id) REFERENCES store (id);

ALTER TABLE invoice ADD CONSTRAINT fk_invoice__cashier_id FOREIGN KEY (cashier_id) REFERENCES user_account (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226063934_added_entity_constraints_InvoiceItem.xml
-- -----------------------------------------------------------------------------
ALTER TABLE invoice_item ADD CONSTRAINT fk_invoice_item__invoice_id FOREIGN KEY (invoice_id) REFERENCES invoice (id);

ALTER TABLE invoice_item ADD CONSTRAINT fk_invoice_item__product_id FOREIGN KEY (product_id) REFERENCES product (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064034_added_entity_constraints_EarningRule.xml
-- -----------------------------------------------------------------------------
ALTER TABLE earning_rule ADD CONSTRAINT fk_earning_rule__category_id FOREIGN KEY (category_id) REFERENCES product_category (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064134_added_entity_constraints_InvoiceRuleHit.xml
-- -----------------------------------------------------------------------------
ALTER TABLE invoice_rule_hit ADD CONSTRAINT fk_invoice_rule_hit__invoice_id FOREIGN KEY (invoice_id) REFERENCES invoice (id);

ALTER TABLE invoice_rule_hit ADD CONSTRAINT fk_invoice_rule_hit__rule_id FOREIGN KEY (rule_id) REFERENCES earning_rule (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064234_added_entity_constraints_Ledger.xml
-- -----------------------------------------------------------------------------
ALTER TABLE ledger ADD CONSTRAINT fk_ledger__wallet_id FOREIGN KEY (wallet_id) REFERENCES wallet (id);

ALTER TABLE ledger ADD CONSTRAINT fk_ledger__invoice_id FOREIGN KEY (invoice_id) REFERENCES invoice (id);

ALTER TABLE ledger ADD CONSTRAINT fk_ledger__voucher_id FOREIGN KEY (voucher_id) REFERENCES voucher (id);

ALTER TABLE ledger ADD CONSTRAINT fk_ledger__reference_ledger_id FOREIGN KEY (reference_ledger_id) REFERENCES ledger (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064334_added_entity_constraints_LedgerAllocation.xml
-- -----------------------------------------------------------------------------
ALTER TABLE ledger_allocation ADD CONSTRAINT fk_ledger_allocation__spend_ledger_id FOREIGN KEY (spend_ledger_id) REFERENCES ledger (id);

ALTER TABLE ledger_allocation ADD CONSTRAINT fk_ledger_allocation__earn_ledger_id FOREIGN KEY (earn_ledger_id) REFERENCES ledger (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064434_added_entity_constraints_AuditLog.xml
-- -----------------------------------------------------------------------------
ALTER TABLE audit_log ADD CONSTRAINT fk_audit_log__actor_id FOREIGN KEY (actor_id) REFERENCES user_account (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064534_added_entity_constraints_SystemConfig.xml
-- -----------------------------------------------------------------------------
ALTER TABLE system_config ADD CONSTRAINT fk_system_config__updated_by_id FOREIGN KEY (updated_by_id) REFERENCES user_account (id);

-- -----------------------------------------------------------------------------
-- Source: config/liquibase/changelog/20231226064634_added_entity_constraints_IdempotencyKey.xml
-- -----------------------------------------------------------------------------
ALTER TABLE idempotency_key ADD CONSTRAINT fk_idempotency_key__member_id FOREIGN KEY (member_id) REFERENCES member (id);

-- -----------------------------------------------------------------------------
-- Seed data: Default System Administrator in user_account
-- -----------------------------------------------------------------------------
INSERT INTO user_account (id, email, password_hash, name, role, status, email_verified, created_at)
VALUES (
  1,
  'admin@loyalty.local',
  '$2a$10$gSAhZrxMllrbgj/kkK9UceBPpChGWJA7SYIb1Mqo.n5aNLq1/oRrC',
  'System Administrator',
  'ADMIN',
  'ACTIVE',
  true,
  CURRENT_TIMESTAMP
) ON CONFLICT (email) DO NOTHING;
