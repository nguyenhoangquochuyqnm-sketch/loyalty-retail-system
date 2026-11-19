-- =============================================================================
-- V13__seed_comprehensive_test_data.sql
-- Comprehensive seed dataset across all modules for frontend & integration testing.
-- Password for seeded staff & customer accounts (except admin@loyalty.local): 'password123'
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Membership Tiers (1..5; tier 5 Titanium stays unused & INACTIVE)
-- -----------------------------------------------------------------------------
INSERT INTO membership_tier (
    id, name, rank_order, threshold, point_multiplier, evaluation_months, benefits, is_active, version
)
VALUES
    (1, 'Silver', 1, 0.00, 1.00, 12, 'Standard member benefits with 1.0x point accumulation', true, 0),
    (2, 'Gold', 2, 5000000.00, 1.20, 12, 'Gold member with 1.2x point accumulation and priority support', true, 0),
    (3, 'Diamond', 3, 20000000.00, 1.50, 12, 'Diamond VIP with 1.5x point accumulation, exclusive gifts and VIP events', true, 0),
    (4, 'Platinum', 4, 50000000.00, 2.00, 12, 'Platinum Executive with 2.0x point accumulation, complimentary drinks, and dedicated concierge', true, 0),
    (5, 'Titanium', 5, 100000000.00, 2.50, 12, 'Legacy ultra-VIP tier with 2.5x point accumulation and private events (currently inactive)', false, 1)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 2. Stores (1..10: 6 managed ACTIVE, 2 unmanaged ACTIVE, 2 INACTIVE)
-- -----------------------------------------------------------------------------
INSERT INTO store (id, name, address, phone, status, created_at)
VALUES
    (1, 'Central Store', '123 Nguyen Hue Street, District 1, Ho Chi Minh City', '028-3829-1234', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '420 day'),
    (2, 'Thu Duc Branch', 'Vo Van Ngan Street, Linh Chieu, Thu Duc City, Ho Chi Minh City', '028-3896-5678', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '400 day'),
    (3, 'Vo Van Tan Flagship', '245 Vo Van Tan Street, District 3, Ho Chi Minh City', '028-3930-2211', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '350 day'),
    (4, 'Thao Dien Boutique', '48 Xuan Thuy Street, Thao Dien, Thu Duc City, Ho Chi Minh City', '028-3744-8899', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '300 day'),
    (5, 'Go Vap Mega Store', '189 Quang Trung Street, Go Vap District, Ho Chi Minh City', '028-3894-3344', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '260 day'),
    (6, 'Binh Thanh Station', '72 Dien Bien Phu Street, Binh Thanh District, Ho Chi Minh City', '028-3512-6677', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '220 day'),
    (7, 'Phu My Hung Branch', '105 Ton Dat Tien Street, District 7, Ho Chi Minh City', '028-5411-9900', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '45 day'),
    (8, 'Tan Binh Airport Plaza', '60 Truong Son Street, Tan Binh District, Ho Chi Minh City', '028-3848-7788', 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '30 day'),
    (9, 'Cho Lon Pop-up Store', '312 Nguyen Trai Street, District 5, Ho Chi Minh City', '028-3855-1122', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '280 day'),
    (10, 'Landmark 81 Kiosk', '720A Dien Bien Phu Street, Binh Thanh District, Ho Chi Minh City', '028-3620-4455', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '190 day')
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 3. User Accounts (Admins, Store Managers, Cashiers, Customers)
-- Safety pre-step for ux_user_account__active_store_manager on stores 2..6
-- -----------------------------------------------------------------------------
UPDATE user_account
SET store_id = NULL
WHERE role = 'STORE_MANAGER'
  AND status = 'ACTIVE'
  AND store_id IN (2, 3, 4, 5, 6)
  AND id NOT IN (10, 11, 12, 13, 14);

UPDATE user_account
SET store_id = 1
WHERE id = 2
  AND email = 'manager@loyalty.local'
  AND status = 'ACTIVE'
  AND store_id IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM user_account u2
      WHERE u2.role = 'STORE_MANAGER'
        AND u2.status = 'ACTIVE'
        AND u2.store_id = 1
        AND u2.id <> 2
  );

INSERT INTO user_account (id, email, password_hash, name, role, status, email_verified, created_at, store_id)
VALUES
    -- Admins
    (5, 'admin.ops@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Nguyen Tran Minh Quan', 'ADMIN', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '400 day', NULL),

    -- Store Managers (at most 1 ACTIVE STORE_MANAGER per store)
    (10, 'manager.thuduc@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Tran Thi Bich Ngoc', 'STORE_MANAGER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '390 day', 2),
    (11, 'manager.d3@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Le Hoang Nam', 'STORE_MANAGER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '340 day', 3),
    (12, 'manager.thaodien@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Pham Minh Chau', 'STORE_MANAGER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '290 day', 4),
    (13, 'manager.govap@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Vo Quoc Huy', 'STORE_MANAGER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '250 day', 5),
    (14, 'manager.binhthanh@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Dang Thu Thao', 'STORE_MANAGER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '210 day', 6),
    (15, 'manager.unassigned1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Hoang Gia Bao', 'STORE_MANAGER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '40 day', NULL),
    (16, 'manager.unassigned2@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Bui Phuong Linh', 'STORE_MANAGER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '25 day', NULL),
    (17, 'manager.locked@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Doan Van Hau', 'STORE_MANAGER', 'LOCKED', true, CURRENT_TIMESTAMP - INTERVAL '360 day', 1),
    (18, 'manager.kiosk.locked@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Ngo Thanh Van', 'STORE_MANAGER', 'LOCKED', true, CURRENT_TIMESTAMP - INTERVAL '180 day', 10),

    -- Cashiers (id 21 & 24 have 0 invoices so delete-cashier flows work)
    (20, 'cashier.central2@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Nguyen Thi Mai', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '320 day', 1),
    (21, 'cashier.central3@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Phan Thanh Binh', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '15 day', 1),
    (22, 'cashier.central.locked@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Ly Hoang Long', 'CASHIER', 'LOCKED', true, CURRENT_TIMESTAMP - INTERVAL '300 day', 1),
    (23, 'cashier.thuduc1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Truong Minh Tuan', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '390 day', 2),
    (24, 'cashier.thuduc2@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Vuong Thuy Tien', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '12 day', 2),
    (25, 'cashier.thuduc.locked@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Hoang Van Khanh', 'CASHIER', 'LOCKED', true, CURRENT_TIMESTAMP - INTERVAL '220 day', 2),
    (26, 'cashier.d3.1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Dinh Ngoc Han', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '340 day', 3),
    (27, 'cashier.d3.2@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Lam Chi Khanh', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '200 day', 3),
    (28, 'cashier.thaodien1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Trinh Gia Han', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '290 day', 4),
    (29, 'cashier.govap1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Mai Xuan Phuoc', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '250 day', 5),
    (30, 'cashier.binhthanh1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Cao Thai Son', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '210 day', 6),
    (31, 'cashier.pmh1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Ngo Kien Huy', 'CASHIER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '35 day', 7),

    -- Customers (id 4 from V2 + 40..58)
    (40, 'customer.diamond@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Nguyen Minh Khang', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '260 day', NULL),
    (41, 'customer.platinum@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Tran Ngoc Lan Anh', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '240 day', NULL),
    (42, 'customer.downgrade@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Le Quang Vinh', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '420 day', NULL),
    (43, 'customer.new@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Pham Thuy Duong', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '1 day', NULL),
    (44, 'customer.silver1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Vo Thanh Phong', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '390 day', NULL),
    (45, 'customer.silver2@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Doan Thi Kim Oanh', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '340 day', NULL),
    (46, 'customer.silver3@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Huynh Quoc Bao', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '360 day', NULL),
    (47, 'customer.silver4@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Bui Xuan Mai', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '120 day', NULL),
    (48, 'customer.silver5@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Dang Huu Nghia', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '180 day', NULL),
    (49, 'customer.gold1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Tran Tuan Kiet', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '220 day', NULL),
    (50, 'customer.gold2@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Nguyen Ngoc Diep', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '210 day', NULL),
    (51, 'customer.gold3@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Le Minh Tri', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '200 day', NULL),
    (52, 'customer.gold4@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Pham Hoang Yen', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '205 day', NULL),
    (53, 'customer.diamond1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Truong Quoc Thai', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '250 day', NULL),
    (54, 'customer.diamond2@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Vo Ngoc Quynh', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '245 day', NULL),
    (55, 'customer.vip1@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Hoang Anh Khoa', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '270 day', NULL),
    (56, 'customer.vip2@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Nguyen Bao Tram', 'CUSTOMER', 'ACTIVE', true, CURRENT_TIMESTAMP - INTERVAL '310 day', NULL),
    (57, 'customer.locked@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Vu Hoang Son', 'CUSTOMER', 'LOCKED', true, CURRENT_TIMESTAMP - INTERVAL '90 day', NULL),
    (58, 'customer.unverified@loyalty.local', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', 'Dang Minh Tam', 'CUSTOMER', 'ACTIVE', false, CURRENT_TIMESTAMP - INTERVAL '5 day', NULL)
ON CONFLICT (email) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 4. Members (1..20) & Wallets (1..20)
-- Update member 1 (customer@loyalty.local) to Gold (tier 2) matching 12m spending
-- -----------------------------------------------------------------------------
INSERT INTO member (id, qr_code, tier_changed_at, created_at, user_id, tier_id)
VALUES
    (1, 'MEM-000001-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '120 day', CURRENT_TIMESTAMP - INTERVAL '300 day', 4, 2)
ON CONFLICT (id) DO UPDATE SET
    tier_id = EXCLUDED.tier_id,
    tier_changed_at = EXCLUDED.tier_changed_at;

INSERT INTO member (id, qr_code, tier_changed_at, created_at, user_id, tier_id)
VALUES
    (2, 'MEM-000002-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '85 day', CURRENT_TIMESTAMP - INTERVAL '260 day', 40, 3),
    (3, 'MEM-000003-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '60 day', CURRENT_TIMESTAMP - INTERVAL '240 day', 41, 4),
    (4, 'MEM-000004-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '380 day', CURRENT_TIMESTAMP - INTERVAL '420 day', 42, 2),
    (5, 'MEM-000005-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 43, 1),
    (6, 'MEM-000006-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '390 day', CURRENT_TIMESTAMP - INTERVAL '390 day', 44, 1),
    (7, 'MEM-000007-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '340 day', CURRENT_TIMESTAMP - INTERVAL '340 day', 45, 1),
    (8, 'MEM-000008-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '360 day', CURRENT_TIMESTAMP - INTERVAL '360 day', 46, 1),
    (9, 'MEM-000009-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '120 day', CURRENT_TIMESTAMP - INTERVAL '120 day', 47, 1),
    (10, 'MEM-000010-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '180 day', CURRENT_TIMESTAMP - INTERVAL '180 day', 48, 1),
    (11, 'MEM-000011-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '50 day', CURRENT_TIMESTAMP - INTERVAL '220 day', 49, 2),
    (12, 'MEM-000012-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '95 day', CURRENT_TIMESTAMP - INTERVAL '210 day', 50, 2),
    (13, 'MEM-000013-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '110 day', CURRENT_TIMESTAMP - INTERVAL '200 day', 51, 2),
    (14, 'MEM-000014-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '140 day', CURRENT_TIMESTAMP - INTERVAL '205 day', 52, 2),
    (15, 'MEM-000015-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '28 day', CURRENT_TIMESTAMP - INTERVAL '250 day', 53, 3),
    (16, 'MEM-000016-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '40 day', CURRENT_TIMESTAMP - INTERVAL '245 day', 54, 3),
    (17, 'MEM-000017-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '65 day', CURRENT_TIMESTAMP - INTERVAL '270 day', 55, 3),
    (18, 'MEM-000018-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '90 day', CURRENT_TIMESTAMP - INTERVAL '310 day', 56, 4),
    (19, 'MEM-000019-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '90 day', CURRENT_TIMESTAMP - INTERVAL '90 day', 57, 1),
    (20, 'MEM-000020-QR-CODE', CURRENT_TIMESTAMP - INTERVAL '5 day', CURRENT_TIMESTAMP - INTERVAL '5 day', 58, 1)
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO wallet (id, balance_cache, version, updated_at, member_id)
VALUES
    (2, 0, 0, CURRENT_TIMESTAMP, 2),
    (3, 0, 0, CURRENT_TIMESTAMP, 3),
    (4, 0, 0, CURRENT_TIMESTAMP, 4),
    (5, 0, 0, CURRENT_TIMESTAMP, 5),
    (6, 0, 0, CURRENT_TIMESTAMP, 6),
    (7, 0, 0, CURRENT_TIMESTAMP, 7),
    (8, 0, 0, CURRENT_TIMESTAMP, 8),
    (9, 0, 0, CURRENT_TIMESTAMP, 9),
    (10, 0, 0, CURRENT_TIMESTAMP, 10),
    (11, 0, 0, CURRENT_TIMESTAMP, 11),
    (12, 0, 0, CURRENT_TIMESTAMP, 12),
    (13, 0, 0, CURRENT_TIMESTAMP, 13),
    (14, 0, 0, CURRENT_TIMESTAMP, 14),
    (15, 0, 0, CURRENT_TIMESTAMP, 15),
    (16, 0, 0, CURRENT_TIMESTAMP, 16),
    (17, 0, 0, CURRENT_TIMESTAMP, 17),
    (18, 0, 0, CURRENT_TIMESTAMP, 18),
    (19, 0, 0, CURRENT_TIMESTAMP, 19),
    (20, 0, 0, CURRENT_TIMESTAMP, 20)
ON CONFLICT (member_id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 5. Product Categories (1..10) & Products (1..30)
-- -----------------------------------------------------------------------------
INSERT INTO product_category (id, name, status)
VALUES
    (4, 'Dairy & Cold Brew', 'ACTIVE'),
    (5, 'Coffee Beans & Tea Leaves', 'ACTIVE'),
    (6, 'Desserts & Pastries', 'ACTIVE'),
    (7, 'Merchandise & Tumblers', 'ACTIVE'),
    (8, 'Seasonal Combos', 'ACTIVE'),
    (9, 'Discontinued Specials', 'INACTIVE'),
    (10, 'Gift Hampers', 'INACTIVE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO product (id, code, name, price, status, category_id)
VALUES
    (4, 'PROD-004', 'Caramel Macchiato', 55000.00, 'ACTIVE', 1),
    (5, 'PROD-005', 'Peach Oolong Tea', 50000.00, 'ACTIVE', 1),
    (6, 'PROD-006', 'Vietnamese Iced Milk Coffee', 40000.00, 'ACTIVE', 1),
    (7, 'PROD-007', 'Pain au Chocolat', 40000.00, 'ACTIVE', 2),
    (8, 'PROD-008', 'Sourdough Baguette', 50000.00, 'ACTIVE', 2),
    (9, 'PROD-009', 'Garlic Cheese Focaccia', 60000.00, 'ACTIVE', 2),
    (10, 'PROD-010', 'Roasted Cashew Pack', 25000.00, 'ACTIVE', 3),
    (11, 'PROD-011', 'Dried Mango Slices', 45000.00, 'ACTIVE', 3),
    (12, 'PROD-012', 'Almond Biscotti Jar', 80000.00, 'ACTIVE', 3),
    (13, 'PROD-013', 'Signature Cold Brew Bottle', 65000.00, 'ACTIVE', 4),
    (14, 'PROD-014', 'Oat Milk Cold Brew', 70000.00, 'ACTIVE', 4),
    (15, 'PROD-015', 'Fresh Greek Yogurt Parfait', 60000.00, 'ACTIVE', 4),
    (16, 'PROD-016', 'Cau Dat Arabica Beans 500g', 250000.00, 'ACTIVE', 5),
    (17, 'PROD-017', 'Specialty Robusta Reserve 1kg', 400000.00, 'ACTIVE', 5),
    (18, 'PROD-018', 'Bao Loc Oolong Tea Tin 250g', 300000.00, 'ACTIVE', 5),
    (19, 'PROD-019', 'Classic Tiramisu Slice', 75000.00, 'ACTIVE', 6),
    (20, 'PROD-020', 'Basque Burnt Cheesecake', 85000.00, 'ACTIVE', 6),
    (21, 'PROD-021', 'Insulated Stainless Tumbler 500ml', 350000.00, 'ACTIVE', 7),
    (22, 'PROD-022', 'Ceramic Pour-Over Dripper Set', 450000.00, 'ACTIVE', 7),
    (23, 'PROD-023', 'Office Breakfast Box (10 Pax)', 500000.00, 'ACTIVE', 8),
    (24, 'PROD-024', 'Corporate Coffee Catering Pack', 650000.00, 'ACTIVE', 8),
    (25, 'PROD-025', 'Pumpkin Spice Latte (Legacy)', 60000.00, 'INACTIVE', 1),
    (26, 'PROD-026', 'Cinnamon Roll Classic (Legacy)', 35000.00, 'INACTIVE', 2),
    (27, 'PROD-027', 'Spiced Gingerbread Latte', 65000.00, 'INACTIVE', 9),
    (28, 'PROD-028', 'Mini Tart Assortment Box', 180000.00, 'INACTIVE', 9),
    (29, 'PROD-029', 'Lunar New Year Gift Hamper', 550000.00, 'INACTIVE', 10),
    (30, 'PROD-030', 'VIP Executive Tasting Box', 650000.00, 'INACTIVE', 10)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 6. Earning Rules (1..10; all ACTIVE rules are mutually non-overlapping)
-- Rules 6, 8, 10 intentionally have 0 invoice_rule_hit rows.
-- -----------------------------------------------------------------------------
INSERT INTO earning_rule (
    id, name, amount_per_point, time_from, time_to, valid_from, valid_to, status, version, category_id
)
VALUES
    (1, 'Global Base Points Rule (2026)', 10000.00, NULL, NULL, CURRENT_DATE - 180, CURRENT_DATE + 365, 'ACTIVE', 0, NULL),
    (2, 'Morning Beverages Bonus (07:00-11:00)', 5000.00, TIME '07:00:00', TIME '11:00:00', CURRENT_DATE - 90, CURRENT_DATE + 180, 'ACTIVE', 0, 1),
    (3, 'Afternoon Tea & Beverages Boost (14:00-17:00)', 8000.00, TIME '14:00:00', TIME '17:00:00', CURRENT_DATE - 90, CURRENT_DATE + 180, 'ACTIVE', 0, 1),
    (4, 'Bakery Fresh Bake Bonus', 5000.00, NULL, NULL, CURRENT_DATE - 120, CURRENT_DATE + 180, 'ACTIVE', 0, 2),
    (5, 'Coffee Beans & Tea Leaves Collector Bonus', 4000.00, NULL, NULL, CURRENT_DATE - 60, CURRENT_DATE + 240, 'ACTIVE', 0, 5),
    (6, 'Merchandise & Tumblers Eco Points', 5000.00, NULL, NULL, CURRENT_DATE - 60, CURRENT_DATE + 240, 'ACTIVE', 0, 7),
    (7, 'Late Night Snacks Happy Hour (20:00-23:30)', 6000.00, TIME '20:00:00', TIME '23:30:00', CURRENT_DATE - 30, CURRENT_DATE + 120, 'ACTIVE', 0, 3),
    (8, 'Desserts Weekend Sweet Treat', 7500.00, NULL, NULL, CURRENT_DATE - 45, CURRENT_DATE + 90, 'INACTIVE', 0, 6),
    (9, '2025 Year-End Global Promotion', 5000.00, NULL, NULL, CURRENT_DATE - 365, CURRENT_DATE - 185, 'INACTIVE', 1, NULL),
    (10, 'Overlapping Global Flash Campaign (Paused)', 2000.00, NULL, NULL, CURRENT_DATE - 10, CURRENT_DATE + 30, 'INACTIVE', 0, NULL)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 7. Rewards (10..21; reward 21 has 0 vouchers for delete testing)
-- -----------------------------------------------------------------------------
INSERT INTO reward (
    id, name, description, discount_type, discount_value, min_invoice_amount, points_required, stock_quantity, validity_days, status, version
)
VALUES
    (13, '30K Morning Coffee Voucher', '30,000 VND off on orders from 100,000 VND', 'FIXED', 30000.00, 100000.00, 60, 85, 45, 'ACTIVE', 0),
    (14, '15% Bakery Pair Discount', '15% off on orders from 120,000 VND', 'PERCENT', 15.00, 120000.00, 80, 60, 30, 'ACTIVE', 0),
    (15, 'Free Specialty Drink (35K)', '35,000 VND off any specialty beverage order from 50,000 VND', 'FIXED', 35000.00, 50000.00, 30, 150, 30, 'ACTIVE', 0),
    (16, '20% Platinum Lounge Discount', '20% off on premium orders from 300,000 VND', 'PERCENT', 20.00, 300000.00, 250, 40, 90, 'ACTIVE', 0),
    (17, '250K Gift Hamper Savings', '250,000 VND off on bulk orders from 800,000 VND (low stock)', 'FIXED', 250000.00, 800000.00, 500, 3, 60, 'ACTIVE', 0),
    (18, 'Limited Mug Exchange Voucher', '150,000 VND off merchandise (currently out of stock)', 'FIXED', 150000.00, 250000.00, 300, 0, 45, 'ACTIVE', 1),
    (19, 'Diamond Luxury Experience (5,000 pts)', '1,000,000 VND VIP catering credit on orders from 2,000,000 VND', 'FIXED', 1000000.00, 2000000.00, 5000, 15, 180, 'ACTIVE', 0),
    (20, '25% Weekend Combo Discount', '25% off on seasonal orders from 400,000 VND', 'PERCENT', 25.00, 400000.00, 350, 20, 14, 'ACTIVE', 0),
    (21, 'Seasonal Summer Draft Reward (Unused)', '75,000 VND inactive draft reward with no redemption history', 'FIXED', 75000.00, 300000.00, 150, 25, 60, 'INACTIVE', 0)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 8. Invoices (101..136 PAID, 137..140 DRAFT, 141..144 CANCELLED)
-- Member 1 (101..108) totals 12,850,000.00 in last 12m (Gold tier progress).
-- Member 3 (112..114) totals 56,400,000.00 in last 12m (Platinum tier).
-- Member 4 (115 @ -13m5d = 5,500,000.00, 116 @ -100d = 1,800,000.00) -> downgrade warning.
-- Cashiers 21 & 24 have 0 invoices so cashier deletion flows can be tested.
-- -----------------------------------------------------------------------------
INSERT INTO invoice (
    id, invoice_no, status, gross_total, discount_amount, total, multiplier_snapshot, created_at, paid_at, member_id, store_id, cashier_id
)
VALUES
    -- Member 1 PAID (101..108, total = 12,850,000.00)
    (101, 'INV-20261119-901', 'PAID', 1850000.00, 0.00, 1850000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '2 hour' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '2 hour', 1, 1, 3),
    (102, 'INV-20261116-901', 'PAID', 2100000.00, 50000.00, 2050000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '3 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '3 day', 1, 1, 20),
    (103, 'INV-20261105-901', 'PAID', 1600000.00, 160000.00, 1440000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '14 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '14 day', 1, 2, 23),
    (104, 'INV-20261005-901', 'PAID', 2000000.00, 0.00, 2000000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '45 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '45 day', 1, 1, 3),
    (105, 'INV-20260905-901', 'PAID', 1560000.00, 0.00, 1560000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '75 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '75 day', 1, 3, 26),
    (106, 'INV-20260722-901', 'PAID', 1800000.00, 50000.00, 1750000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '120 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '120 day', 1, 1, 22),
    (107, 'INV-20260513-901', 'PAID', 1200000.00, 0.00, 1200000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '190 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '190 day', 1, 4, 28),
    (108, 'INV-20260314-901', 'PAID', 1000000.00, 0.00, 1000000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '250 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '250 day', 1, 1, 3),

    -- Member 2 PAID (109..111)
    (109, 'INV-20260423-901', 'PAID', 9500000.00, 0.00, 9500000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '210 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '210 day', 2, 1, 3),
    (110, 'INV-20260831-901', 'PAID', 8500000.00, 50000.00, 8450000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '80 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '80 day', 2, 2, 23),
    (111, 'INV-20261109-901', 'PAID', 8400000.00, 0.00, 8400000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '10 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '10 day', 2, 3, 27),

    -- Member 3 PAID (112..114, total = 56,400,000.00)
    (112, 'INV-20260622-901', 'PAID', 22000000.00, 0.00, 22000000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '150 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '150 day', 3, 3, 26),
    (113, 'INV-20260920-901', 'PAID', 18500000.00, 100000.00, 18400000.00, 2.00, CURRENT_TIMESTAMP - INTERVAL '60 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '60 day', 3, 1, 3),
    (114, 'INV-20261114-901', 'PAID', 16000000.00, 0.00, 16000000.00, 2.00, CURRENT_TIMESTAMP - INTERVAL '5 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '5 day', 3, 4, 28),

    -- Member 4 PAID (115 @ 13m+5d ago, 116 @ 100d ago)
    (115, 'INV-20251014-901', 'PAID', 5500000.00, 0.00, 5500000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '13 month' - INTERVAL '5 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '13 month' - INTERVAL '5 day', 4, 2, 23),
    (116, 'INV-20260811-901', 'PAID', 1800000.00, 0.00, 1800000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '100 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '100 day', 4, 2, 23),

    -- Members 6..18 PAID (117..136)
    (117, 'INV-20261119-902', 'PAID', 450000.00, 0.00, 450000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '1 hour' - INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '1 hour', 6, 5, 29),
    (118, 'INV-20261118-901', 'PAID', 600000.00, 0.00, 600000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '1 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '1 day', 7, 6, 30),
    (119, 'INV-20261112-901', 'PAID', 800000.00, 80000.00, 720000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '7 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '7 day', 8, 4, 28),
    (120, 'INV-20261028-901', 'PAID', 1200000.00, 0.00, 1200000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '22 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '22 day', 9, 5, 29),
    (121, 'INV-20261015-901', 'PAID', 950000.00, 0.00, 950000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '35 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '35 day', 10, 6, 30),
    (122, 'INV-20260930-901', 'PAID', 5400000.00, 0.00, 5400000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '50 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '50 day', 11, 1, 20),
    (123, 'INV-20260816-901', 'PAID', 6200000.00, 0.00, 6200000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '95 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '95 day', 12, 2, 23),
    (124, 'INV-20260801-901', 'PAID', 5800000.00, 0.00, 5800000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '110 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '110 day', 13, 3, 27),
    (125, 'INV-20260702-901', 'PAID', 5200000.00, 0.00, 5200000.00, 1.20, CURRENT_TIMESTAMP - INTERVAL '140 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '140 day', 14, 4, 28),
    (126, 'INV-20260607-901', 'PAID', 11000000.00, 0.00, 11000000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '165 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '165 day', 15, 5, 29),
    (127, 'INV-20261022-901', 'PAID', 10500000.00, 250000.00, 10250000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '28 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '28 day', 15, 1, 3),
    (128, 'INV-20260523-901', 'PAID', 12000000.00, 0.00, 12000000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '180 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '180 day', 16, 6, 30),
    (129, 'INV-20261010-901', 'PAID', 9200000.00, 0.00, 9200000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '40 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '40 day', 16, 2, 23),
    (130, 'INV-20260403-901', 'PAID', 10500000.00, 0.00, 10500000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '230 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '230 day', 17, 3, 26),
    (131, 'INV-20260915-901', 'PAID', 10200000.00, 30000.00, 10170000.00, 1.50, CURRENT_TIMESTAMP - INTERVAL '65 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '65 day', 17, 5, 29),
    (132, 'INV-20260217-901', 'PAID', 28000000.00, 0.00, 28000000.00, 2.00, CURRENT_TIMESTAMP - INTERVAL '275 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '275 day', 18, 1, 22),
    (133, 'INV-20260821-901', 'PAID', 24000000.00, 0.00, 24000000.00, 2.00, CURRENT_TIMESTAMP - INTERVAL '90 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '90 day', 18, 6, 30),
    (134, 'INV-20260123-901', 'PAID', 750000.00, 0.00, 750000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '300 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '300 day', 6, 2, 23),
    (135, 'INV-20251229-901', 'PAID', 900000.00, 0.00, 900000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '325 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '325 day', 7, 5, 29),
    (136, 'INV-20251204-901', 'PAID', 1100000.00, 0.00, 1100000.00, 1.00, CURRENT_TIMESTAMP - INTERVAL '350 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '350 day', 8, 6, 30),

    -- Active DRAFT invoices (137..140; future created_at prevents immediate DraftInvoiceCleanupJob cancellation)
    (137, NULL, 'DRAFT', 320000.00, 50000.00, 270000.00, NULL, CURRENT_TIMESTAMP + INTERVAL '7 day', NULL, 1, 1, 3),
    (138, NULL, 'DRAFT', 450000.00, 0.00, 450000.00, NULL, CURRENT_TIMESTAMP + INTERVAL '7 day', NULL, 2, 1, 3),
    (139, NULL, 'DRAFT', 250000.00, 25000.00, 225000.00, NULL, CURRENT_TIMESTAMP + INTERVAL '7 day', NULL, 6, 2, 23),
    (140, NULL, 'DRAFT', 0.00, 0.00, 0.00, NULL, CURRENT_TIMESTAMP + INTERVAL '7 day', NULL, 7, 1, 20),

    -- CANCELLED invoices (141..144)
    (141, NULL, 'CANCELLED', 180000.00, 0.00, 180000.00, NULL, CURRENT_TIMESTAMP - INTERVAL '18 day', NULL, 8, 1, 3),
    (142, NULL, 'CANCELLED', 240000.00, 0.00, 240000.00, NULL, CURRENT_TIMESTAMP - INTERVAL '12 day', NULL, 9, 2, 23),
    (143, NULL, 'CANCELLED', 350000.00, 0.00, 350000.00, NULL, CURRENT_TIMESTAMP - INTERVAL '6 day', NULL, 10, 3, 26),
    (144, NULL, 'CANCELLED', 500000.00, 0.00, 500000.00, NULL, CURRENT_TIMESTAMP - INTERVAL '2 day', NULL, 11, 4, 28)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 9. Invoice Items (SUM(line_total) = invoice.gross_total for every non-empty invoice)
-- -----------------------------------------------------------------------------
INSERT INTO invoice_item (
    id, product_name, category_name, category_id, unit_price, quantity, line_total, invoice_id, product_id
)
VALUES
    -- Invoice 101: 1,850,000
    (101, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 3, 1500000.00, 101, 23),
    (102, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 1, 250000.00, 101, 16),
    (103, 'Peach Oolong Tea', 'Beverages', 1, 50000.00, 2, 100000.00, 101, 5),

    -- Invoice 102: 2,100,000
    (104, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 4, 1600000.00, 102, 17),
    (105, 'Sourdough Baguette', 'Bakery', 2, 50000.00, 10, 500000.00, 102, 8),

    -- Invoice 103: 1,600,000
    (106, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 4, 1200000.00, 103, 18),
    (107, 'Peach Oolong Tea', 'Beverages', 1, 50000.00, 8, 400000.00, 103, 5),

    -- Invoice 104: 2,000,000
    (108, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 3, 1500000.00, 104, 23),
    (109, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 2, 500000.00, 104, 16),

    -- Invoice 105: 1,560,000
    (110, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 2, 1300000.00, 105, 24),
    (111, 'Signature Cold Brew Bottle', 'Dairy & Cold Brew', 4, 65000.00, 4, 260000.00, 105, 13),

    -- Invoice 106: 1,800,000
    (112, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 4, 1600000.00, 106, 17),
    (113, 'Pain au Chocolat', 'Bakery', 2, 40000.00, 5, 200000.00, 106, 7),

    -- Invoice 107: 1,200,000
    (114, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 2, 1000000.00, 107, 23),
    (115, 'Peach Oolong Tea', 'Beverages', 1, 50000.00, 4, 200000.00, 107, 5),

    -- Invoice 108: 1,000,000
    (116, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 2, 800000.00, 108, 17),
    (117, 'Vietnamese Iced Milk Coffee', 'Beverages', 1, 40000.00, 5, 200000.00, 108, 6),

    -- Invoice 109: 9,500,000
    (118, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 10, 6500000.00, 109, 24),
    (119, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 10, 3000000.00, 109, 18),

    -- Invoice 110: 8,500,000
    (120, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 10, 5000000.00, 110, 23),
    (121, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 14, 3500000.00, 110, 16),

    -- Invoice 111: 8,400,000
    (122, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 10, 6500000.00, 111, 24),
    (123, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 4, 1600000.00, 111, 17),
    (124, 'Butter Croissant', 'Bakery', 2, 30000.00, 10, 300000.00, 111, 3),

    -- Invoice 112: 22,000,000
    (125, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 20, 13000000.00, 112, 24),
    (126, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 18, 9000000.00, 112, 23),

    -- Invoice 113: 18,500,000
    (127, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 20, 10000000.00, 113, 23),
    (128, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 20, 8000000.00, 113, 17),
    (129, 'Sourdough Baguette', 'Bakery', 2, 50000.00, 10, 500000.00, 113, 8),

    -- Invoice 114: 16,000,000
    (130, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 20, 13000000.00, 114, 24),
    (131, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 10, 3000000.00, 114, 18),

    -- Invoice 115: 5,500,000
    (132, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 10, 5000000.00, 115, 23),
    (133, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 2, 500000.00, 115, 16),

    -- Invoice 116: 1,800,000
    (134, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 3, 1500000.00, 116, 23),
    (135, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 1, 300000.00, 116, 18),

    -- Invoice 117: 450,000
    (136, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 1, 250000.00, 117, 16),
    (137, 'Peach Oolong Tea', 'Beverages', 1, 50000.00, 4, 200000.00, 117, 5),

    -- Invoice 118: 600,000
    (138, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 2, 500000.00, 118, 16),
    (139, 'Roasted Cashew Pack', 'Snacks', 3, 25000.00, 4, 100000.00, 118, 10),

    -- Invoice 119: 800,000
    (140, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 1, 500000.00, 119, 23),
    (141, 'Peach Oolong Tea', 'Beverages', 1, 50000.00, 6, 300000.00, 119, 5),

    -- Invoice 120: 1,200,000
    (142, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 2, 1000000.00, 120, 23),
    (143, 'Sourdough Baguette', 'Bakery', 2, 50000.00, 4, 200000.00, 120, 8),

    -- Invoice 121: 950,000
    (144, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 1, 650000.00, 121, 24),
    (145, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 1, 300000.00, 121, 18),

    -- Invoice 122: 5,400,000
    (146, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 10, 5000000.00, 122, 23),
    (147, 'Peach Oolong Tea', 'Beverages', 1, 50000.00, 8, 400000.00, 122, 5),

    -- Invoice 123: 6,200,000
    (148, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 8, 5200000.00, 123, 24),
    (149, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 4, 1000000.00, 123, 16),

    -- Invoice 124: 5,800,000
    (150, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 10, 5000000.00, 124, 23),
    (151, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 2, 800000.00, 124, 17),

    -- Invoice 125: 5,200,000
    (152, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 8, 4000000.00, 125, 23),
    (153, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 4, 1200000.00, 125, 18),

    -- Invoice 126: 11,000,000
    (154, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 20, 10000000.00, 126, 23),
    (155, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 4, 1000000.00, 126, 16),

    -- Invoice 127: 10,500,000
    (156, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 10, 6500000.00, 127, 24),
    (157, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 10, 4000000.00, 127, 17),

    -- Invoice 128: 12,000,000
    (158, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 20, 10000000.00, 128, 23),
    (159, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 5, 2000000.00, 128, 17),

    -- Invoice 129: 9,200,000
    (160, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 10, 6500000.00, 129, 24),
    (161, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 9, 2700000.00, 129, 18),

    -- Invoice 130: 10,500,000
    (162, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 15, 7500000.00, 130, 23),
    (163, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 10, 3000000.00, 130, 18),

    -- Invoice 131: 10,200,000
    (164, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 12, 7800000.00, 131, 24),
    (165, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 6, 2400000.00, 131, 17),

    -- Invoice 132: 28,000,000
    (166, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 40, 20000000.00, 132, 23),
    (167, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 20, 8000000.00, 132, 17),

    -- Invoice 133: 24,000,000
    (168, 'Corporate Coffee Catering Pack', 'Seasonal Combos', 8, 650000.00, 30, 19500000.00, 133, 24),
    (169, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 15, 4500000.00, 133, 18),

    -- Invoice 134: 750,000
    (170, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 1, 500000.00, 134, 23),
    (171, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 1, 250000.00, 134, 16),

    -- Invoice 135: 900,000
    (172, 'Specialty Robusta Reserve 1kg', 'Coffee Beans & Tea Leaves', 5, 400000.00, 2, 800000.00, 135, 17),
    (173, 'Roasted Cashew Pack', 'Snacks', 3, 25000.00, 4, 100000.00, 135, 10),

    -- Invoice 136: 1,100,000
    (174, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 2, 1000000.00, 136, 23),
    (175, 'Sourdough Baguette', 'Bakery', 2, 50000.00, 2, 100000.00, 136, 8),

    -- Draft 137: 320,000
    (176, 'Cau Dat Arabica Beans 500g', 'Coffee Beans & Tea Leaves', 5, 250000.00, 1, 250000.00, 137, 16),
    (177, 'Espresso Coffee', 'Beverages', 1, 35000.00, 2, 70000.00, 137, 1),

    -- Draft 138: 450,000
    (178, 'Bao Loc Oolong Tea Tin 250g', 'Coffee Beans & Tea Leaves', 5, 300000.00, 1, 300000.00, 138, 18),
    (179, 'Peach Oolong Tea', 'Beverages', 1, 50000.00, 3, 150000.00, 138, 5),

    -- Draft 139: 250,000
    (180, 'Matcha Latte', 'Beverages', 1, 45000.00, 4, 180000.00, 139, 2),
    (181, 'Espresso Coffee', 'Beverages', 1, 35000.00, 2, 70000.00, 139, 1),

    -- Cancelled 141..144
    (182, 'Matcha Latte', 'Beverages', 1, 45000.00, 4, 180000.00, 141, 2),
    (183, 'Almond Biscotti Jar', 'Snacks', 3, 80000.00, 3, 240000.00, 142, 12),
    (184, 'Espresso Coffee', 'Beverages', 1, 35000.00, 10, 350000.00, 143, 1),
    (185, 'Office Breakfast Box (10 Pax)', 'Seasonal Combos', 8, 500000.00, 1, 500000.00, 144, 23)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 10. Invoice Rule Hits (Rules 6, 8, 10 intentionally have 0 hits)
-- -----------------------------------------------------------------------------
INSERT INTO invoice_rule_hit (id, matched_amount, raw_points, invoice_id, rule_id)
VALUES
    (101, 1850000.00, 185.00, 101, 1),
    (102, 100000.00, 20.00, 101, 2),
    (103, 2100000.00, 210.00, 102, 1),
    (104, 500000.00, 100.00, 102, 4),
    (105, 1600000.00, 160.00, 103, 1),
    (106, 400000.00, 50.00, 103, 3),
    (107, 2000000.00, 200.00, 104, 1),
    (108, 500000.00, 125.00, 104, 5),
    (109, 1560000.00, 156.00, 105, 1),
    (110, 1800000.00, 180.00, 106, 1),
    (111, 200000.00, 40.00, 106, 4),
    (112, 1200000.00, 240.00, 107, 9),
    (113, 1000000.00, 200.00, 108, 9),
    (114, 9500000.00, 1166.67, 109, 9),
    (115, 8500000.00, 850.00, 110, 1),
    (116, 8400000.00, 840.00, 111, 1),
    (117, 22000000.00, 2200.00, 112, 1),
    (118, 18500000.00, 1850.00, 113, 1),
    (119, 16000000.00, 1600.00, 114, 1),
    (120, 5500000.00, 550.00, 115, 9),
    (121, 1800000.00, 180.00, 116, 1),
    (122, 450000.00, 45.00, 117, 1),
    (123, 250000.00, 62.50, 117, 5),
    (124, 600000.00, 60.00, 118, 1),
    (125, 100000.00, 16.67, 118, 7),
    (126, 800000.00, 80.00, 119, 1),
    (127, 300000.00, 60.00, 119, 2),
    (128, 1200000.00, 120.00, 120, 1),
    (129, 200000.00, 40.00, 120, 4),
    (130, 950000.00, 95.00, 121, 1),
    (131, 5400000.00, 540.00, 122, 1),
    (132, 6200000.00, 620.00, 123, 1),
    (133, 5800000.00, 580.00, 124, 1),
    (134, 5200000.00, 520.00, 125, 1),
    (135, 11000000.00, 1100.00, 126, 1),
    (136, 10500000.00, 1050.00, 127, 1),
    (137, 12000000.00, 1200.00, 128, 1),
    (138, 9200000.00, 920.00, 129, 1),
    (139, 10500000.00, 1050.00, 130, 9),
    (140, 10200000.00, 1020.00, 131, 1),
    (141, 28000000.00, 2800.00, 132, 9),
    (142, 24000000.00, 2400.00, 133, 1),
    (143, 750000.00, 150.00, 134, 9),
    (144, 900000.00, 180.00, 135, 9),
    (145, 1100000.00, 220.00, 136, 9)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 11. Vouchers (101..132 across all 5 VoucherStatus values)
-- Note: idempotency_key was dropped in V11.
-- -----------------------------------------------------------------------------
INSERT INTO voucher (
    id, code, discount_type, discount_value, min_invoice_amount, status, issued_at, expiry_date, locked_at, lock_expires_at, used_at, reward_id, member_id, invoice_id, cancelled_by_id
)
VALUES
    -- Member 1 vouchers (101..110 covering ACTIVE, PENDING_USE, USED, EXPIRED, CANCELLED)
    (101, '11111111-1111-4111-8111-111111111101', 'FIXED', 50000.00, 200000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '5 day', CURRENT_TIMESTAMP + INTERVAL '85 day', NULL, NULL, NULL, 10, 1, NULL, NULL),
    (102, '11111111-1111-4111-8111-111111111102', 'FIXED', 50000.00, 200000.00, 'PENDING_USE', CURRENT_TIMESTAMP - INTERVAL '10 day', CURRENT_TIMESTAMP + INTERVAL '80 day', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '7 day', NULL, 10, 1, 137, NULL),
    (103, '11111111-1111-4111-8111-111111111103', 'FIXED', 50000.00, 200000.00, 'USED', CURRENT_TIMESTAMP - INTERVAL '20 day', CURRENT_TIMESTAMP + INTERVAL '70 day', CURRENT_TIMESTAMP - INTERVAL '3 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '3 day' + INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '3 day', 10, 1, 102, NULL),
    (104, '11111111-1111-4111-8111-111111111104', 'PERCENT', 10.00, 0.00, 'USED', CURRENT_TIMESTAMP - INTERVAL '30 day', CURRENT_TIMESTAMP + INTERVAL '10 day', CURRENT_TIMESTAMP - INTERVAL '14 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '14 day' + INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '14 day', 11, 1, 103, NULL),
    (105, '11111111-1111-4111-8111-111111111105', 'FIXED', 50000.00, 200000.00, 'USED', CURRENT_TIMESTAMP - INTERVAL '150 day', CURRENT_TIMESTAMP - INTERVAL '60 day', CURRENT_TIMESTAMP - INTERVAL '120 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '120 day' + INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '120 day', 10, 1, 106, NULL),
    (106, '11111111-1111-4111-8111-111111111106', 'FIXED', 30000.00, 100000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '2 day', CURRENT_TIMESTAMP + INTERVAL '43 day', NULL, NULL, NULL, 13, 1, NULL, NULL),
    (107, '11111111-1111-4111-8111-111111111107', 'PERCENT', 15.00, 120000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '4 day', CURRENT_TIMESTAMP + INTERVAL '26 day', NULL, NULL, NULL, 14, 1, NULL, NULL),
    (108, '11111111-1111-4111-8111-111111111108', 'FIXED', 35000.00, 50000.00, 'EXPIRED', CURRENT_TIMESTAMP - INTERVAL '45 day', CURRENT_TIMESTAMP - INTERVAL '15 day', NULL, NULL, NULL, 15, 1, NULL, NULL),
    (109, '11111111-1111-4111-8111-111111111109', 'PERCENT', 10.00, 0.00, 'EXPIRED', CURRENT_TIMESTAMP - INTERVAL '60 day', CURRENT_TIMESTAMP - INTERVAL '30 day', NULL, NULL, NULL, 11, 1, NULL, NULL),
    (110, '11111111-1111-4111-8111-111111111110', 'FIXED', 30000.00, 100000.00, 'CANCELLED', CURRENT_TIMESTAMP - INTERVAL '12 day', CURRENT_TIMESTAMP + INTERVAL '33 day', NULL, NULL, NULL, 13, 1, NULL, 1),

    -- Members 2..18 vouchers (111..132)
    (111, '11111111-1111-4111-8111-111111111111', 'FIXED', 50000.00, 200000.00, 'USED', CURRENT_TIMESTAMP - INTERVAL '100 day', CURRENT_TIMESTAMP - INTERVAL '10 day', CURRENT_TIMESTAMP - INTERVAL '80 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '80 day' + INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '80 day', 10, 2, 110, NULL),
    (112, '11111111-1111-4111-8111-111111111112', 'PERCENT', 20.00, 300000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '15 day', CURRENT_TIMESTAMP + INTERVAL '75 day', NULL, NULL, NULL, 16, 2, NULL, NULL),
    (113, '11111111-1111-4111-8111-111111111113', 'PERCENT', 25.00, 400000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '3 day', CURRENT_TIMESTAMP + INTERVAL '11 day', NULL, NULL, NULL, 20, 2, NULL, NULL),
    (114, '11111111-1111-4111-8111-111111111114', 'FIXED', 100000.00, 500000.00, 'USED', CURRENT_TIMESTAMP - INTERVAL '90 day', CURRENT_TIMESTAMP - INTERVAL '30 day', CURRENT_TIMESTAMP - INTERVAL '60 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '60 day' + INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '60 day', 12, 3, 113, NULL),
    (115, '11111111-1111-4111-8111-111111111115', 'PERCENT', 10.00, 0.00, 'PENDING_USE', CURRENT_TIMESTAMP - INTERVAL '2 day', CURRENT_TIMESTAMP + INTERVAL '28 day', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP + INTERVAL '7 day', NULL, 11, 6, 139, NULL),
    (116, '11111111-1111-4111-8111-111111111116', 'FIXED', 35000.00, 50000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP + INTERVAL '29 day', NULL, NULL, NULL, 15, 7, NULL, NULL),
    (117, '11111111-1111-4111-8111-111111111117', 'PERCENT', 10.00, 0.00, 'USED', CURRENT_TIMESTAMP - INTERVAL '20 day', CURRENT_TIMESTAMP + INTERVAL '10 day', CURRENT_TIMESTAMP - INTERVAL '7 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '7 day' + INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '7 day', 11, 8, 119, NULL),
    (118, '11111111-1111-4111-8111-111111111118', 'PERCENT', 15.00, 120000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '5 day', CURRENT_TIMESTAMP + INTERVAL '25 day', NULL, NULL, NULL, 14, 9, NULL, NULL),
    (119, '11111111-1111-4111-8111-111111111119', 'FIXED', 35000.00, 50000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '10 day', CURRENT_TIMESTAMP + INTERVAL '20 day', NULL, NULL, NULL, 15, 10, NULL, NULL),
    (120, '11111111-1111-4111-8111-111111111120', 'PERCENT', 20.00, 300000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '8 day', CURRENT_TIMESTAMP + INTERVAL '82 day', NULL, NULL, NULL, 16, 11, NULL, NULL),
    (121, '11111111-1111-4111-8111-111111111121', 'FIXED', 250000.00, 800000.00, 'USED', CURRENT_TIMESTAMP - INTERVAL '45 day', CURRENT_TIMESTAMP + INTERVAL '15 day', CURRENT_TIMESTAMP - INTERVAL '28 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '28 day' + INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '28 day', 17, 15, 127, NULL),
    (122, '11111111-1111-4111-8111-111111111122', 'FIXED', 150000.00, 250000.00, 'CANCELLED', CURRENT_TIMESTAMP - INTERVAL '10 day', CURRENT_TIMESTAMP + INTERVAL '35 day', NULL, NULL, NULL, 18, 12, NULL, 5),
    (123, '11111111-1111-4111-8111-111111111123', 'FIXED', 30000.00, 100000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '5 day', CURRENT_TIMESTAMP + INTERVAL '40 day', NULL, NULL, NULL, 13, 13, NULL, NULL),
    (124, '11111111-1111-4111-8111-111111111124', 'PERCENT', 15.00, 120000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '7 day', CURRENT_TIMESTAMP + INTERVAL '23 day', NULL, NULL, NULL, 14, 14, NULL, NULL),
    (125, '11111111-1111-4111-8111-111111111125', 'FIXED', 50000.00, 200000.00, 'EXPIRED', CURRENT_TIMESTAMP - INTERVAL '120 day', CURRENT_TIMESTAMP - INTERVAL '30 day', NULL, NULL, NULL, 10, 15, NULL, NULL),
    (126, '11111111-1111-4111-8111-111111111126', 'PERCENT', 20.00, 300000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '6 day', CURRENT_TIMESTAMP + INTERVAL '84 day', NULL, NULL, NULL, 16, 16, NULL, NULL),
    (127, '11111111-1111-4111-8111-111111111127', 'FIXED', 30000.00, 100000.00, 'USED', CURRENT_TIMESTAMP - INTERVAL '80 day', CURRENT_TIMESTAMP - INTERVAL '35 day', CURRENT_TIMESTAMP - INTERVAL '65 day' - INTERVAL '10 minute', CURRENT_TIMESTAMP - INTERVAL '65 day' + INTERVAL '5 minute', CURRENT_TIMESTAMP - INTERVAL '65 day', 13, 17, 131, NULL),
    (128, '11111111-1111-4111-8111-111111111128', 'FIXED', 1000000.00, 2000000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '10 day', CURRENT_TIMESTAMP + INTERVAL '170 day', NULL, NULL, NULL, 19, 18, NULL, NULL),
    (129, '11111111-1111-4111-8111-111111111129', 'FIXED', 100000.00, 500000.00, 'EXPIRED', CURRENT_TIMESTAMP - INTERVAL '100 day', CURRENT_TIMESTAMP - INTERVAL '40 day', NULL, NULL, NULL, 12, 18, NULL, NULL),
    (130, '11111111-1111-4111-8111-111111111130', 'PERCENT', 25.00, 400000.00, 'ACTIVE', CURRENT_TIMESTAMP - INTERVAL '4 day', CURRENT_TIMESTAMP + INTERVAL '10 day', NULL, NULL, NULL, 20, 3, NULL, NULL),
    (131, '11111111-1111-4111-8111-111111111131', 'PERCENT', 10.00, 0.00, 'EXPIRED', CURRENT_TIMESTAMP - INTERVAL '100 day', CURRENT_TIMESTAMP - INTERVAL '70 day', NULL, NULL, NULL, 11, 4, NULL, NULL),
    (132, '11111111-1111-4111-8111-111111111132', 'FIXED', 30000.00, 100000.00, 'CANCELLED', CURRENT_TIMESTAMP - INTERVAL '20 day', CURRENT_TIMESTAMP + INTERVAL '25 day', NULL, NULL, NULL, 13, 6, NULL, 1)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 12. Ledgers (EARN 101..140, REDEEM 201..232, EXPIRE 301..305)
-- -----------------------------------------------------------------------------
-- 12a. EARN entries from PAID invoices (101..136)
INSERT INTO ledger (
    id, entry_type, points_delta, expires_at, created_at, wallet_id, invoice_id, voucher_id, reference_ledger_id
)
VALUES
    (101, 'EARN', 240, (CURRENT_TIMESTAMP - INTERVAL '2 hour') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '2 hour', 1, 101, NULL, NULL),
    (102, 'EARN', 280, (CURRENT_TIMESTAMP - INTERVAL '3 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '3 day', 1, 102, NULL, NULL),
    (103, 'EARN', 210, (CURRENT_TIMESTAMP - INTERVAL '14 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '14 day', 1, 103, NULL, NULL),
    (104, 'EARN', 260, (CURRENT_TIMESTAMP - INTERVAL '45 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '45 day', 1, 104, NULL, NULL),
    (105, 'EARN', 220, (CURRENT_TIMESTAMP - INTERVAL '75 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '75 day', 1, 105, NULL, NULL),
    (106, 'EARN', 200, (CURRENT_TIMESTAMP - INTERVAL '120 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '120 day', 1, 106, NULL, NULL),
    (107, 'EARN', 320, (CURRENT_TIMESTAMP - INTERVAL '190 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '190 day', 1, 107, NULL, NULL),
    (108, 'EARN', 290, (CURRENT_TIMESTAMP - INTERVAL '250 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '250 day', 1, 108, NULL, NULL),

    (109, 'EARN', 1400, (CURRENT_TIMESTAMP - INTERVAL '210 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '210 day', 2, 109, NULL, NULL),
    (110, 'EARN', 1300, (CURRENT_TIMESTAMP - INTERVAL '80 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '80 day', 2, 110, NULL, NULL),
    (111, 'EARN', 1260, (CURRENT_TIMESTAMP - INTERVAL '10 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '10 day', 2, 111, NULL, NULL),

    (112, 'EARN', 3300, (CURRENT_TIMESTAMP - INTERVAL '150 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '150 day', 3, 112, NULL, NULL),
    (113, 'EARN', 3700, (CURRENT_TIMESTAMP - INTERVAL '60 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '60 day', 3, 113, NULL, NULL),
    (114, 'EARN', 3200, (CURRENT_TIMESTAMP - INTERVAL '5 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '5 day', 3, 114, NULL, NULL),

    (115, 'EARN', 660, CURRENT_TIMESTAMP - INTERVAL '1 month' - INTERVAL '5 day', CURRENT_TIMESTAMP - INTERVAL '13 month' - INTERVAL '5 day', 4, 115, NULL, NULL),
    (116, 'EARN', 216, (CURRENT_TIMESTAMP - INTERVAL '100 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '100 day', 4, 116, NULL, NULL),

    (117, 'EARN', 90, (CURRENT_TIMESTAMP - INTERVAL '1 hour') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '1 hour', 6, 117, NULL, NULL),
    (118, 'EARN', 120, (CURRENT_TIMESTAMP - INTERVAL '1 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '1 day', 7, 118, NULL, NULL),
    (119, 'EARN', 160, (CURRENT_TIMESTAMP - INTERVAL '7 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '7 day', 8, 119, NULL, NULL),
    (120, 'EARN', 240, (CURRENT_TIMESTAMP - INTERVAL '22 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '22 day', 9, 120, NULL, NULL),
    (121, 'EARN', 190, (CURRENT_TIMESTAMP - INTERVAL '35 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '35 day', 10, 121, NULL, NULL),
    (122, 'EARN', 800, (CURRENT_TIMESTAMP - INTERVAL '50 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '50 day', 11, 122, NULL, NULL),
    (123, 'EARN', 900, (CURRENT_TIMESTAMP - INTERVAL '95 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '95 day', 12, 123, NULL, NULL),
    (124, 'EARN', 840, (CURRENT_TIMESTAMP - INTERVAL '110 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '110 day', 13, 124, NULL, NULL),
    (125, 'EARN', 750, (CURRENT_TIMESTAMP - INTERVAL '140 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '140 day', 14, 125, NULL, NULL),
    (126, 'EARN', 1650, (CURRENT_TIMESTAMP - INTERVAL '165 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '165 day', 15, 126, NULL, NULL),
    (127, 'EARN', 1575, (CURRENT_TIMESTAMP - INTERVAL '28 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '28 day', 15, 127, NULL, NULL),
    (128, 'EARN', 1800, (CURRENT_TIMESTAMP - INTERVAL '180 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '180 day', 16, 128, NULL, NULL),
    (129, 'EARN', 1380, (CURRENT_TIMESTAMP - INTERVAL '40 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '40 day', 16, 129, NULL, NULL),
    (130, 'EARN', 1575, (CURRENT_TIMESTAMP - INTERVAL '230 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '230 day', 17, 130, NULL, NULL),
    (131, 'EARN', 1530, (CURRENT_TIMESTAMP - INTERVAL '65 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '65 day', 17, 131, NULL, NULL),
    (132, 'EARN', 5600, (CURRENT_TIMESTAMP - INTERVAL '275 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '275 day', 18, 132, NULL, NULL),
    (133, 'EARN', 4800, (CURRENT_TIMESTAMP - INTERVAL '90 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '90 day', 18, 133, NULL, NULL),
    (134, 'EARN', 150, (CURRENT_TIMESTAMP - INTERVAL '300 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '300 day', 6, 134, NULL, NULL),
    (135, 'EARN', 180, (CURRENT_TIMESTAMP - INTERVAL '325 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '325 day', 7, 135, NULL, NULL),
    (136, 'EARN', 220, (CURRENT_TIMESTAMP - INTERVAL '350 day') + INTERVAL '12 month', CURRENT_TIMESTAMP - INTERVAL '350 day', 8, 136, NULL, NULL),

    -- Historical expired EARN lots (137..140) for wallets 1, 2, 6, 4
    (137, 'EARN', 150, CURRENT_TIMESTAMP - INTERVAL '15 day', CURRENT_TIMESTAMP - INTERVAL '380 day', 1, NULL, NULL, NULL),
    (138, 'EARN', 300, CURRENT_TIMESTAMP - INTERVAL '15 day', CURRENT_TIMESTAMP - INTERVAL '400 day', 2, NULL, NULL, NULL),
    (139, 'EARN', 120, CURRENT_TIMESTAMP - INTERVAL '15 day', CURRENT_TIMESTAMP - INTERVAL '380 day', 6, NULL, NULL, NULL),
    (140, 'EARN', 120, CURRENT_TIMESTAMP - INTERVAL '15 day', CURRENT_TIMESTAMP - INTERVAL '380 day', 4, NULL, NULL, NULL)
ON CONFLICT (id) DO NOTHING;

-- 12b. REDEEM entries (201..232 matching vouchers 101..132)
INSERT INTO ledger (
    id, entry_type, points_delta, expires_at, created_at, wallet_id, invoice_id, voucher_id, reference_ledger_id
)
VALUES
    (201, 'REDEEM', -100, NULL, CURRENT_TIMESTAMP - INTERVAL '5 day', 1, NULL, 101, NULL),
    (202, 'REDEEM', -100, NULL, CURRENT_TIMESTAMP - INTERVAL '10 day', 1, NULL, 102, NULL),
    (203, 'REDEEM', -100, NULL, CURRENT_TIMESTAMP - INTERVAL '20 day', 1, NULL, 103, NULL),
    (204, 'REDEEM', -50, NULL, CURRENT_TIMESTAMP - INTERVAL '30 day', 1, NULL, 104, NULL),
    (205, 'REDEEM', -100, NULL, CURRENT_TIMESTAMP - INTERVAL '150 day', 1, NULL, 105, NULL),
    (206, 'REDEEM', -60, NULL, CURRENT_TIMESTAMP - INTERVAL '2 day', 1, NULL, 106, NULL),
    (207, 'REDEEM', -80, NULL, CURRENT_TIMESTAMP - INTERVAL '4 day', 1, NULL, 107, NULL),
    (208, 'REDEEM', -30, NULL, CURRENT_TIMESTAMP - INTERVAL '45 day', 1, NULL, 108, NULL),
    (209, 'REDEEM', -50, NULL, CURRENT_TIMESTAMP - INTERVAL '60 day', 1, NULL, 109, NULL),
    (210, 'REDEEM', -60, NULL, CURRENT_TIMESTAMP - INTERVAL '12 day', 1, NULL, 110, NULL),
    (211, 'REDEEM', -100, NULL, CURRENT_TIMESTAMP - INTERVAL '100 day', 2, NULL, 111, NULL),
    (212, 'REDEEM', -250, NULL, CURRENT_TIMESTAMP - INTERVAL '15 day', 2, NULL, 112, NULL),
    (213, 'REDEEM', -350, NULL, CURRENT_TIMESTAMP - INTERVAL '3 day', 2, NULL, 113, NULL),
    (214, 'REDEEM', -200, NULL, CURRENT_TIMESTAMP - INTERVAL '90 day', 3, NULL, 114, NULL),
    (215, 'REDEEM', -50, NULL, CURRENT_TIMESTAMP - INTERVAL '2 day', 6, NULL, 115, NULL),
    (216, 'REDEEM', -30, NULL, CURRENT_TIMESTAMP - INTERVAL '1 day', 7, NULL, 116, NULL),
    (217, 'REDEEM', -50, NULL, CURRENT_TIMESTAMP - INTERVAL '20 day', 8, NULL, 117, NULL),
    (218, 'REDEEM', -80, NULL, CURRENT_TIMESTAMP - INTERVAL '5 day', 9, NULL, 118, NULL),
    (219, 'REDEEM', -30, NULL, CURRENT_TIMESTAMP - INTERVAL '10 day', 10, NULL, 119, NULL),
    (220, 'REDEEM', -250, NULL, CURRENT_TIMESTAMP - INTERVAL '8 day', 11, NULL, 120, NULL),
    (221, 'REDEEM', -500, NULL, CURRENT_TIMESTAMP - INTERVAL '45 day', 15, NULL, 121, NULL),
    (222, 'REDEEM', -300, NULL, CURRENT_TIMESTAMP - INTERVAL '10 day', 12, NULL, 122, NULL),
    (223, 'REDEEM', -60, NULL, CURRENT_TIMESTAMP - INTERVAL '5 day', 13, NULL, 123, NULL),
    (224, 'REDEEM', -80, NULL, CURRENT_TIMESTAMP - INTERVAL '7 day', 14, NULL, 124, NULL),
    (225, 'REDEEM', -100, NULL, CURRENT_TIMESTAMP - INTERVAL '120 day', 15, NULL, 125, NULL),
    (226, 'REDEEM', -250, NULL, CURRENT_TIMESTAMP - INTERVAL '6 day', 16, NULL, 126, NULL),
    (227, 'REDEEM', -60, NULL, CURRENT_TIMESTAMP - INTERVAL '80 day', 17, NULL, 127, NULL),
    (228, 'REDEEM', -5000, NULL, CURRENT_TIMESTAMP - INTERVAL '10 day', 18, NULL, 128, NULL),
    (229, 'REDEEM', -200, NULL, CURRENT_TIMESTAMP - INTERVAL '100 day', 18, NULL, 129, NULL),
    (230, 'REDEEM', -350, NULL, CURRENT_TIMESTAMP - INTERVAL '4 day', 3, NULL, 130, NULL),
    (231, 'REDEEM', -50, NULL, CURRENT_TIMESTAMP - INTERVAL '100 day', 4, NULL, 131, NULL),
    (232, 'REDEEM', -60, NULL, CURRENT_TIMESTAMP - INTERVAL '20 day', 6, NULL, 132, NULL)
ON CONFLICT (id) DO NOTHING;

-- 12c. FIFO Ledger Allocations (101..132; each REDEEM fully allocated to a same-wallet EARN lot)
INSERT INTO ledger_allocation (id, points, spend_ledger_id, earn_ledger_id)
VALUES
    (101, 100, 201, 104),
    (102, 100, 202, 104),
    (103, 100, 203, 105),
    (104, 50, 204, 105),
    (105, 100, 205, 108),
    (106, 60, 206, 103),
    (107, 80, 207, 103),
    (108, 30, 208, 137),
    (109, 50, 209, 137),
    (110, 60, 210, 105),
    (111, 100, 211, 109),
    (112, 250, 212, 109),
    (113, 350, 213, 109),
    (114, 200, 214, 112),
    (115, 50, 215, 134),
    (116, 30, 216, 135),
    (117, 50, 217, 136),
    (118, 80, 218, 120),
    (119, 30, 219, 121),
    (120, 250, 220, 122),
    (121, 500, 221, 126),
    (122, 300, 222, 123),
    (123, 60, 223, 124),
    (124, 80, 224, 125),
    (125, 100, 225, 126),
    (126, 250, 226, 128),
    (127, 60, 227, 130),
    (128, 5000, 228, 132),
    (129, 200, 229, 132),
    (130, 350, 230, 112),
    (131, 50, 231, 115),
    (132, 60, 232, 134)
ON CONFLICT (id) DO NOTHING;

-- 12d. EXPIRE entries (301..305; clear all unspent points from expired EARN lots)
INSERT INTO ledger (
    id, entry_type, points_delta, expires_at, created_at, wallet_id, invoice_id, voucher_id, reference_ledger_id
)
VALUES
    (301, 'EXPIRE', -70, NULL, CURRENT_TIMESTAMP - INTERVAL '15 day', 1, NULL, NULL, 137),
    (302, 'EXPIRE', -300, NULL, CURRENT_TIMESTAMP - INTERVAL '15 day', 2, NULL, NULL, 138),
    (303, 'EXPIRE', -120, NULL, CURRENT_TIMESTAMP - INTERVAL '15 day', 6, NULL, NULL, 139),
    (304, 'EXPIRE', -120, NULL, CURRENT_TIMESTAMP - INTERVAL '15 day', 4, NULL, NULL, 140),
    (305, 'EXPIRE', -610, NULL, CURRENT_TIMESTAMP - INTERVAL '1 month' - INTERVAL '5 day', 4, NULL, NULL, 115)
ON CONFLICT (id) DO NOTHING;

-- 12e. Synchronize wallet.balance_cache with ledger entries
UPDATE wallet w
SET balance_cache = COALESCE((SELECT SUM(l.points_delta) FROM ledger l WHERE l.wallet_id = w.id), 0),
    updated_at = CURRENT_TIMESTAMP
WHERE w.id BETWEEN 1 AND 20;

-- -----------------------------------------------------------------------------
-- 13. Tier History (101..122; references only tiers 1..4 so tier 5 can be deleted)
-- -----------------------------------------------------------------------------
INSERT INTO tier_history (id, reason, period_spending, changed_at, member_id, from_tier_id, to_tier_id)
VALUES
    (101, 'UPGRADE', 5500000.00, CURRENT_TIMESTAMP - INTERVAL '120 day', 1, 1, 2),
    (102, 'UPGRADE', 5800000.00, CURRENT_TIMESTAMP - INTERVAL '200 day', 2, 1, 2),
    (103, 'UPGRADE', 21000000.00, CURRENT_TIMESTAMP - INTERVAL '85 day', 2, 2, 3),
    (104, 'UPGRADE', 6200000.00, CURRENT_TIMESTAMP - INTERVAL '220 day', 3, 1, 2),
    (105, 'UPGRADE', 22000000.00, CURRENT_TIMESTAMP - INTERVAL '150 day', 3, 2, 3),
    (106, 'UPGRADE', 56400000.00, CURRENT_TIMESTAMP - INTERVAL '60 day', 3, 3, 4),
    (107, 'UPGRADE', 5500000.00, CURRENT_TIMESTAMP - INTERVAL '380 day', 4, 1, 2),
    (108, 'DOWNGRADE', 3200000.00, CURRENT_TIMESTAMP - INTERVAL '180 day', 6, 2, 1),
    (109, 'REEVALUATION', 1950000.00, CURRENT_TIMESTAMP - INTERVAL '95 day', 7, 2, 1),
    (110, 'DOWNGRADE', 2400000.00, CURRENT_TIMESTAMP - INTERVAL '145 day', 8, 2, 1),
    (111, 'UPGRADE', 5400000.00, CURRENT_TIMESTAMP - INTERVAL '50 day', 11, 1, 2),
    (112, 'UPGRADE', 6200000.00, CURRENT_TIMESTAMP - INTERVAL '95 day', 12, 1, 2),
    (113, 'UPGRADE', 5800000.00, CURRENT_TIMESTAMP - INTERVAL '110 day', 13, 1, 2),
    (114, 'UPGRADE', 5200000.00, CURRENT_TIMESTAMP - INTERVAL '140 day', 14, 1, 2),
    (115, 'UPGRADE', 6000000.00, CURRENT_TIMESTAMP - INTERVAL '165 day', 15, 1, 2),
    (116, 'UPGRADE', 21250000.00, CURRENT_TIMESTAMP - INTERVAL '28 day', 15, 2, 3),
    (117, 'UPGRADE', 21200000.00, CURRENT_TIMESTAMP - INTERVAL '40 day', 16, 2, 3),
    (118, 'UPGRADE', 20670000.00, CURRENT_TIMESTAMP - INTERVAL '65 day', 17, 2, 3),
    (119, 'UPGRADE', 52000000.00, CURRENT_TIMESTAMP - INTERVAL '90 day', 18, 3, 4),
    (120, 'DOWNGRADE', 4100000.00, CURRENT_TIMESTAMP - INTERVAL '210 day', 9, 2, 1),
    (121, 'REEVALUATION', 5100000.00, CURRENT_TIMESTAMP - INTERVAL '175 day', 12, 1, 2),
    (122, 'REEVALUATION', 20500000.00, CURRENT_TIMESTAMP - INTERVAL '130 day', 17, 2, 3)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 14. Audit Logs (101..132 across actions, entities, JSON diffs, violations, System)
-- -----------------------------------------------------------------------------
INSERT INTO audit_log (id, action, reason, entity_type, entity_id, old_value, new_value, created_at, actor_id)
VALUES
    (101, 'STORE_CREATED', 'Expanded retail presence to District 3 flagship', 'STORE', 3, NULL, '{"name":"Vo Van Tan Flagship","status":"ACTIVE"}', CURRENT_TIMESTAMP - INTERVAL '350 day', 1),
    (102, 'STORE_STATUS_UPDATED', 'Seasonal pop-up lease concluded', 'STORE', 9, 'ACTIVE', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '60 day', 1),
    (103, 'STORE_STATUS_UPDATED', 'Kiosk closed for mall renovation', 'STORE', 10, 'ACTIVE', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '45 day', 5),
    (104, 'STORE_MANAGER_STORE_UPDATED', 'Assigned branch manager to Thu Duc Branch', 'USER_ACCOUNT', 10, NULL, '2', CURRENT_TIMESTAMP - INTERVAL '340 day', 1),
    (105, 'STORE_MANAGER_STATUS_UPDATED', 'Manager account locked on leave of absence', 'USER_ACCOUNT', 17, 'ACTIVE', 'LOCKED', CURRENT_TIMESTAMP - INTERVAL '30 day', 1),
    (106, 'CASHIER_STATUS_UPDATED', 'Suspended after shift handover discrepancy', 'USER_ACCOUNT', 22, 'ACTIVE', 'LOCKED', CURRENT_TIMESTAMP - INTERVAL '25 day', 2),
    (107, 'CASHIER_STATUS_UPDATED', 'Locked temporary contract account', 'USER_ACCOUNT', 25, 'ACTIVE', 'LOCKED', CURRENT_TIMESTAMP - INTERVAL '20 day', 10),
    (108, 'CATEGORY_STATUS_UPDATED', 'Archived seasonal discontinued menu', 'PRODUCT_CATEGORY', 9, 'ACTIVE', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '40 day', 1),
    (109, 'CATEGORY_STATUS_UPDATED', 'Archived Lunar New Year gift hampers', 'PRODUCT_CATEGORY', 10, 'ACTIVE', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '35 day', 5),
    (110, 'PRODUCT_UPDATED', 'Adjusted price for Arabica harvest cost', 'PRODUCT', 16, '{"name":"Cau Dat Arabica Beans 500g","price":230000,"status":"ACTIVE"}', '{"name":"Cau Dat Arabica Beans 500g","price":250000,"status":"ACTIVE"}', CURRENT_TIMESTAMP - INTERVAL '50 day', 1),
    (111, 'PRODUCT_STATUS_UPDATED', 'Discontinued pumpkin spice seasonal recipe', 'PRODUCT', 25, 'ACTIVE', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '38 day', 5),
    (112, 'TIER_UPDATED', 'Adjusted Diamond threshold and benefits copy', 'MEMBERSHIP_TIER', 3, '{"threshold":25000000,"pointMultiplier":1.5,"benefits":"Legacy Diamond VIP"}', '{"threshold":20000000,"pointMultiplier":1.5,"benefits":"Diamond VIP with 1.5x point accumulation, exclusive gifts and VIP events"}', CURRENT_TIMESTAMP - INTERVAL '90 day', 1),
    (113, 'TIER_CREATED', 'Introduced Platinum executive tier', 'MEMBERSHIP_TIER', 4, NULL, '{"name":"Platinum","rankOrder":4,"threshold":50000000,"pointMultiplier":2.0}', CURRENT_TIMESTAMP - INTERVAL '95 day', 1),
    (114, 'TIER_STATUS_UPDATED', 'Kept Titanium tier inactive pending Q1 launch', 'MEMBERSHIP_TIER', 5, 'true', 'false', CURRENT_TIMESTAMP - INTERVAL '70 day', 1),
    (115, 'EARNING_RULE_UPDATED', 'Extended validity window for Bakery bonus', 'EARNING_RULE', 4, '{"amountPerPoint":6000,"validTo":"2026-12-31","status":"ACTIVE"}', '{"amountPerPoint":5000,"validTo":"2027-05-18","status":"ACTIVE"}', CURRENT_TIMESTAMP - INTERVAL '32 day', 1),
    (116, 'EARNING_RULE_STATUS_UPDATED', 'Paused weekend desserts campaign pending review', 'EARNING_RULE', 8, 'ACTIVE', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '18 day', 5),
    (117, 'REWARD_UPDATED', 'Updated discount value on Weekend Combo reward', 'REWARD', 20, '{"discountValue":20,"pointsRequired":300,"validityDays":14}', '{"discountValue":25,"pointsRequired":350,"validityDays":14}', CURRENT_TIMESTAMP - INTERVAL '28 day', 1),
    (118, 'REWARD_STOCK_UPDATED', 'Restocked 50K Discount Voucher batch', 'REWARD', 10, '25', '45', CURRENT_TIMESTAMP - INTERVAL '15 day', 1),
    (119, 'REWARD_STATUS_UPDATED', 'Deactivated legacy 100K VIP reward', 'REWARD', 12, 'ACTIVE', 'INACTIVE', CURRENT_TIMESTAMP - INTERVAL '55 day', 5),
    (120, 'VOUCHER_CANCELLED', 'Cancelled upon customer support request', 'VOUCHER', 110, 'ACTIVE', 'CANCELLED', CURRENT_TIMESTAMP - INTERVAL '11 day', 1),
    (121, 'VOUCHER_CANCELLED', 'Revoked voucher due to out-of-stock mug line', 'VOUCHER', 122, 'ACTIVE', 'CANCELLED', CURRENT_TIMESTAMP - INTERVAL '9 day', 5),
    (122, 'VOUCHER_REPLACED', 'Cashier swapped voucher on customer request', 'INVOICE', 102, '11111111-1111-4111-8111-111111111101', '11111111-1111-4111-8111-111111111103', CURRENT_TIMESTAMP - INTERVAL '3 day', 20),
    (123, 'SYSTEM_CONFIG_UPDATED', 'Adjusted draft invoice expiry window', 'SYSTEM_CONFIG', 3, '{"configKey":"invoice.draftTtlMinutes","configValue":"60"}', '{"configKey":"invoice.draftTtlMinutes","configValue":"120"}', CURRENT_TIMESTAMP - INTERVAL '21 day', 1),
    (124, 'SYSTEM_CONFIG_UPDATED', 'Extended POS voucher lock timeout', 'SYSTEM_CONFIG', 1, '{"configKey":"voucher.lockTtlMinutes","configValue":"10"}', '{"configKey":"voucher.lockTtlMinutes","configValue":"15"}', CURRENT_TIMESTAMP - INTERVAL '20 day', 5),
    (125, 'SECURITY_VIOLATION', 'Store manager attempted to access cashier from another store', 'USER_ACCOUNT', 23, NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '8 day', 2),
    (126, 'SCOPE_VIOLATION', 'Store manager attempted to access revenue report of store(s) [2, 3]', 'STORE', 2, NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '6 day', 2),
    (127, 'SECURITY_VIOLATION', 'Customer attempted to access another member invoice', 'INVOICE', 109, NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '4 day', 4),
    (128, 'LOGOUT', 'SINGLE_DEVICE', 'USER_ACCOUNT', 3, NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '2 day', 3),
    (129, 'LOGOUT', 'ALL_DEVICES', 'USER_ACCOUNT', 4, NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '1 day', 4),
    (130, 'TIER_EVALUATION_JOB', 'Nightly batch reevaluation completed', 'MEMBER', 7, '{"tier":"Gold","periodSpending":1950000}', '{"tier":"Silver","periodSpending":1950000}', CURRENT_TIMESTAMP - INTERVAL '95 day', NULL),
    (131, 'LEDGER_EXPIRY_JOB', 'Expired unallocated 12-month earn lot points', 'WALLET', 1, '{"expiredLots":1,"balance":1940}', '{"expiredPoints":70,"balance":1870}', CURRENT_TIMESTAMP - INTERVAL '15 day', NULL),
    (132, 'DRAFT_CLEANUP_JOB', 'Auto-cancelled stale unpaid draft invoices', 'INVOICE', 141, 'DRAFT', 'CANCELLED', CURRENT_TIMESTAMP - INTERVAL '18 day', NULL)
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 15. Idempotency Keys, OTP Verifications, Refresh Tokens, Token Denylist
-- -----------------------------------------------------------------------------
INSERT INTO idempotency_key (id, id_key, response_snapshot, created_at, expires_at, member_id)
VALUES
    (101, 'idem-seed-member1-reward13', '{"voucherId":106,"voucherCode":"11111111-1111-4111-8111-111111111106","expiryDate":"2027-01-01T00:00:00Z","pointsSpent":60}', CURRENT_TIMESTAMP - INTERVAL '2 hour', CURRENT_TIMESTAMP + INTERVAL '22 hour', 1),
    (102, 'idem-seed-member7-reward15', '{"voucherId":116,"voucherCode":"11111111-1111-4111-8111-111111111116","expiryDate":"2026-12-18T00:00:00Z","pointsSpent":30}', CURRENT_TIMESTAMP - INTERVAL '3 hour', CURRENT_TIMESTAMP + INTERVAL '21 hour', 7),
    (103, 'idem-seed-member1-expired', '{"voucherId":101,"voucherCode":"11111111-1111-4111-8111-111111111101","expiryDate":"2027-02-12T00:00:00Z","pointsSpent":100}', CURRENT_TIMESTAMP - INTERVAL '5 day', CURRENT_TIMESTAMP - INTERVAL '4 day', 1),
    (104, 'idem-seed-member2-expired', '{"voucherId":112,"voucherCode":"11111111-1111-4111-8111-111111111112","expiryDate":"2027-02-02T00:00:00Z","pointsSpent":250}', CURRENT_TIMESTAMP - INTERVAL '15 day', CURRENT_TIMESTAMP - INTERVAL '14 day', 2)
ON CONFLICT (id) DO NOTHING;

INSERT INTO otp_verification (id, email, name, password_hash, otp_hash, attempts, expires_at, consumed_at)
VALUES
    (3, 'pending.otp@loyalty.local', 'Pending OTP User', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', '$2a$10$bw5ZGhzDAQWDdK4xNtMcPOJVC6oAtZfPMnt.xo.Co2styphd60VWy', 1, CURRENT_TIMESTAMP + INTERVAL '30 day', NULL),
    (4, 'customer.silver1@loyalty.local', 'Vo Thanh Phong', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', '$2a$10$bw5ZGhzDAQWDdK4xNtMcPOJVC6oAtZfPMnt.xo.Co2styphd60VWy', 0, CURRENT_TIMESTAMP - INTERVAL '9 day', CURRENT_TIMESTAMP - INTERVAL '10 day'),
    (5, 'expired.otp@loyalty.local', 'Expired OTP User', '$2a$10$Slk..lMl3ZduspPYPh9lBeGvTD.jsUxPMni5v74cuBOWKyFRQnmUy', '$2a$10$bw5ZGhzDAQWDdK4xNtMcPOJVC6oAtZfPMnt.xo.Co2styphd60VWy', 4, CURRENT_TIMESTAMP - INTERVAL '1 day', NULL)
ON CONFLICT (id) DO NOTHING;

INSERT INTO refresh_token (id, token_hash, expires_at, revoked_at, user_id)
VALUES
    (101, '1010101010101010101010101010101010101010101010101010101010101010', CURRENT_TIMESTAMP + INTERVAL '6 day', NULL, 1),
    (102, '2020202020202020202020202020202020202020202020202020202020202020', CURRENT_TIMESTAMP + INTERVAL '5 day', NULL, 2),
    (103, '3030303030303030303030303030303030303030303030303030303030303030', CURRENT_TIMESTAMP + INTERVAL '4 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 4),
    (104, '4040404040404040404040404040404040404040404040404040404040404040', CURRENT_TIMESTAMP - INTERVAL '3 day', NULL, 40),
    (105, '5050505050505050505050505050505050505050505050505050505050505050', CURRENT_TIMESTAMP - INTERVAL '35 day', CURRENT_TIMESTAMP - INTERVAL '36 day', 3)
ON CONFLICT (id) DO NOTHING;

INSERT INTO token_denylist (id, jti, expires_at, created_at)
VALUES
    (101, 'seed-jti-logout-active-101', CURRENT_TIMESTAMP + INTERVAL '12 hour', CURRENT_TIMESTAMP - INTERVAL '1 hour'),
    (102, 'seed-jti-logout-active-102', CURRENT_TIMESTAMP + INTERVAL '18 hour', CURRENT_TIMESTAMP - INTERVAL '30 minute'),
    (103, 'seed-jti-logout-expired-103', CURRENT_TIMESTAMP - INTERVAL '2 day', CURRENT_TIMESTAMP - INTERVAL '3 day')
ON CONFLICT (id) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 16. Advance Hibernate sequence_generator safely past all seeded IDs
-- -----------------------------------------------------------------------------
SELECT setval('sequence_generator', GREATEST((SELECT last_value FROM sequence_generator), 5000), true);
