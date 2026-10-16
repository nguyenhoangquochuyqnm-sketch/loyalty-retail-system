-- =============================================================================
-- V2__seed_initial_data.sql
-- Seed baseline master data: Membership Tiers, Stores, User Accounts,
-- Customer Members & Wallets, and Pre-configured OTP verification records
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Membership Tiers
-- Standard tiers: Silver (default), Gold, Diamond
-- -----------------------------------------------------------------------------
INSERT INTO membership_tier (
    id, name, rank_order, threshold, point_multiplier, evaluation_months, benefits, is_active, version
)
VALUES
    (1, 'Silver', 1, 0.00, 1.00, 12, 'Standard member benefits with 1.0x point accumulation', true, 0),
    (2, 'Gold', 2, 5000000.00, 1.20, 12, 'Gold member with 1.2x point accumulation and priority support', true, 0),
    (3, 'Diamond', 3, 20000000.00, 1.50, 12, 'Diamond VIP with 1.5x point accumulation, exclusive gifts and VIP events', true, 0)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    rank_order = EXCLUDED.rank_order,
    threshold = EXCLUDED.threshold,
    point_multiplier = EXCLUDED.point_multiplier,
    evaluation_months = EXCLUDED.evaluation_months,
    benefits = EXCLUDED.benefits,
    is_active = EXCLUDED.is_active;

-- -----------------------------------------------------------------------------
-- 2. Stores
-- Physical retail branch stores for Store Managers and Cashiers
-- -----------------------------------------------------------------------------
INSERT INTO store (id, name, address, phone, status, created_at)
VALUES
    (1, 'Central Store', '123 Nguyen Hue Street, District 1, Ho Chi Minh City', '028-3829-1234', 'ACTIVE', CURRENT_TIMESTAMP),
    (2, 'Thu Duc Branch', 'Vo Van Ngan Street, Linh Chieu, Thu Duc City, Ho Chi Minh City', '028-3896-5678', 'ACTIVE', CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 3. User Accounts
-- Seed accounts for all roles (password for manager/cashier/customer: 'password123')
-- Admin: admin@loyalty.local / admin (seeded in V1)
-- -----------------------------------------------------------------------------
INSERT INTO user_account (id, email, password_hash, name, role, status, email_verified, created_at, store_id)
VALUES
    (2, 'manager@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Store Manager', 'STORE_MANAGER', 'ACTIVE', true, CURRENT_TIMESTAMP, 1),
    (3, 'cashier@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Store Cashier', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP, 1),
    (4, 'customer@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Loyal Customer', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP, NULL)
ON CONFLICT (email) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 4. Customer Member & Wallet (for customer@loyalty.local - id: 4)
-- -----------------------------------------------------------------------------
INSERT INTO member (id, qr_code, tier_changed_at, created_at, user_id, tier_id)
VALUES
    (1, 'MEM-000001-QR-CODE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 4, 1)
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO wallet (id, balance_cache, version, updated_at, member_id)
VALUES
    (1, 500, 0, CURRENT_TIMESTAMP, 1)
ON CONFLICT (member_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 5. Ready-to-Test OTP Verification Records
-- Test credentials:
-- Email: 'otp.test@loyalty.local' -> OTP: '123456'
-- Email: 'test@uit.edu.vn'        -> OTP: '123456'
-- Both accounts have valid future expiration (30 days) and consumed_at = NULL
-- -----------------------------------------------------------------------------
DELETE FROM otp_verification WHERE email IN ('otp.test@loyalty.local', 'test@uit.edu.vn');

INSERT INTO otp_verification (id, email, name, password_hash, otp_hash, attempts, expires_at, consumed_at)
VALUES
    (1, 'otp.test@loyalty.local', 'OTP Test User', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', '$2a$10$bw5ZGhzDAQWDdK4xNtMcPOJVC6oAtZfPMnt.xo.Co2styphd60VWy', 0, CURRENT_TIMESTAMP + INTERVAL '30 day', NULL),
    (2, 'test@uit.edu.vn', 'UIT Student', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', '$2a$10$bw5ZGhzDAQWDdK4xNtMcPOJVC6oAtZfPMnt.xo.Co2styphd60VWy', 0, CURRENT_TIMESTAMP + INTERVAL '30 day', NULL)
ON CONFLICT (id) DO UPDATE SET
    email = EXCLUDED.email,
    name = EXCLUDED.name,
    password_hash = EXCLUDED.password_hash,
    otp_hash = EXCLUDED.otp_hash,
    attempts = 0,
    expires_at = EXCLUDED.expires_at,
    consumed_at = NULL;

-- -----------------------------------------------------------------------------
-- 6. Product Categories & Sample Products
-- -----------------------------------------------------------------------------
INSERT INTO product_category (id, name, status)
VALUES
    (1, 'Beverages', 'ACTIVE'),
    (2, 'Bakery', 'ACTIVE'),
    (3, 'Snacks', 'ACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO product (id, code, name, price, status, category_id)
VALUES
    (1, 'PROD-001', 'Espresso Coffee', 35000.00, 'ACTIVE', 1),
    (2, 'PROD-002', 'Matcha Latte', 45000.00, 'ACTIVE', 1),
    (3, 'PROD-003', 'Butter Croissant', 30000.00, 'ACTIVE', 2)
ON CONFLICT (id) DO NOTHING;
