-- =============================================================================
-- V9__align_redemption_constraints_and_seed.sql
-- Align idempotency_key and ledger_allocation constraints with ERD/API spec,
-- and seed baseline EARN ledger lots and active/inactive rewards for testing.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. idempotency_key unique constraint
-- ERD & Section 3.2: Unique constraint on (id_key, member_id)
-- -----------------------------------------------------------------------------
ALTER TABLE idempotency_key DROP CONSTRAINT IF EXISTS ux_idempotency_key__id_key;
ALTER TABLE idempotency_key ADD CONSTRAINT ux_idempotency_key__id_key_member_id UNIQUE (id_key, member_id);

-- -----------------------------------------------------------------------------
-- 2. ledger_allocation constraints
-- ERD: spend_ledger_id and earn_ledger_id NOT NULL, points > 0
-- -----------------------------------------------------------------------------
ALTER TABLE ledger_allocation ALTER COLUMN spend_ledger_id SET NOT NULL;
ALTER TABLE ledger_allocation ALTER COLUMN earn_ledger_id SET NOT NULL;
ALTER TABLE ledger_allocation ADD CONSTRAINT chk_ledger_allocation__points CHECK (points > 0);

-- -----------------------------------------------------------------------------
-- 3. Seed initial EARN ledger lot for Customer Wallet (wallet_id: 1, balance: 500)
-- Matches seeded balance_cache = 500 in V2 so FIFO point allocation can operate.
-- -----------------------------------------------------------------------------
INSERT INTO ledger (
    id, entry_type, points_delta, expires_at, created_at, wallet_id, invoice_id, voucher_id, reference_ledger_id
)
VALUES (
    1,
    'EARN',
    500,
    CURRENT_TIMESTAMP + INTERVAL '12 month',
    CURRENT_TIMESTAMP,
    1,
    NULL,
    NULL,
    NULL
) ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 4. Seed sample Rewards for Catalog & Redemption Testing
-- (Section 3.1 & 10.1 of API specification)
-- -----------------------------------------------------------------------------
INSERT INTO reward (
    id, name, description, discount_type, discount_value, min_invoice_amount, points_required, stock_quantity, validity_days, status, version
)
VALUES
    (10, '50K Discount Voucher', '50,000 VND off on orders from 200,000 VND', 'FIXED', 50000.00, 200000.00, 100, 45, 90, 'ACTIVE', 0),
    (11, '10% Beverage Discount', '10% off on all beverages', 'PERCENT', 10.00, 0.00, 50, 120, 30, 'ACTIVE', 0),
    (12, '100K VIP Discount', '100,000 VND off on orders from 500,000 VND', 'FIXED', 100000.00, 500000.00, 200, 10, 60, 'INACTIVE', 0)
ON CONFLICT (id) DO NOTHING;
