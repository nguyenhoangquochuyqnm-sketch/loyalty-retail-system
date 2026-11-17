# Database ERD

```mermaid
erDiagram
    store {
        bigint id PK
        varchar name UK
        varchar address
        varchar phone
        varchar status "ACTIVE or INACTIVE"
        timestamp created_at
    }
    user_account {
        bigint id PK
        varchar email UK
        varchar password_hash "BCrypt"
        varchar name
        varchar role "CUSTOMER CASHIER STORE_MANAGER ADMIN"
        varchar status "ACTIVE or LOCKED"
        boolean email_verified
        bigint store_id FK "null for customer and admin, unique active STORE_MANAGER per store"
        timestamp created_at
    }
    refresh_token {
        bigint id PK
        bigint user_id FK
        varchar token_hash UK
        timestamp expires_at
        timestamp revoked_at
    }
    otp_verification {
        bigint id PK
        varchar email
        varchar name
        varchar password_hash
        varchar otp_hash
        int attempts
        timestamp expires_at
        timestamp consumed_at
    }
    idempotency_key {
        bigint id PK
        varchar id_key "unique (id_key, member_id)"
        text response_snapshot
        timestamp created_at
        timestamp expires_at
        bigint member_id FK "unique (id_key, member_id)"
    }
    member {
        bigint id PK
        bigint user_id FK, UK
        varchar qr_code UK "random opaque token"
        bigint tier_id FK
        timestamp tier_changed_at
        timestamp created_at
    }
    membership_tier {
        bigint id PK
        varchar name UK
        int rank_order UK
        decimal threshold "spending to qualify"
        decimal point_multiplier
        int evaluation_months
        text benefits
        boolean is_active
        bigint version "optimistic lock"
    }
    tier_history {
        bigint id PK
        bigint member_id FK
        bigint from_tier_id FK
        bigint to_tier_id FK
        varchar reason "UPGRADE DOWNGRADE REEVALUATION"
        decimal period_spending
        timestamp changed_at
    }
    wallet {
        bigint id PK
        bigint member_id FK, UK
        bigint balance_cache "derived from ledger"
        bigint version "optimistic lock"
        timestamp updated_at
    }
    ledger {
        bigint id PK
        bigint wallet_id FK
        varchar entry_type "EARN REDEEM EXPIRE"
        int points_delta "signed"
        timestamp expires_at "EARN lots only"
        bigint invoice_id FK "EARN only, UNIQUE"
        bigint voucher_id FK "REDEEM only, UNIQUE"
        bigint reference_ledger_id FK "EXPIRE only, unique (reference_ledger_id, entry_type)"
        timestamp created_at
    }
    ledger_allocation {
        bigint id PK
        bigint spend_ledger_id FK
        bigint earn_ledger_id FK
        int points
    }
    earning_rule {
        bigint id PK
        varchar name
        decimal amount_per_point "10000 means 10000 VND = 1 point"
        bigint category_id FK "null means whole invoice"
        time time_from "null means all day"
        time time_to
        date valid_from
        date valid_to
        varchar status "ACTIVE or INACTIVE"
        bigint version
    }
    invoice_rule_hit {
        bigint id PK
        bigint invoice_id FK
        bigint rule_id FK
        decimal matched_amount
        decimal raw_points
    }
    product_category {
        bigint id PK
        varchar name UK
        varchar status "ACTIVE or INACTIVE"
    }
    product {
        bigint id PK
        varchar code UK
        varchar name
        decimal price
        bigint category_id FK
        varchar status "ACTIVE or INACTIVE"
    }
    invoice {
        bigint id PK
        varchar invoice_no UK
        bigint member_id FK "NOT NULL"
        bigint store_id FK
        bigint cashier_id FK
        varchar status "DRAFT PAID CANCELLED"
        decimal gross_total "points base"
        decimal discount_amount
        decimal total "payable"
        decimal multiplier_snapshot
        timestamp created_at
        timestamp paid_at
    }
    invoice_item {
        bigint id PK
        bigint invoice_id FK
        bigint product_id FK
        varchar category_name "snapshot"
        bigint category_id "snapshot"
        varchar product_name "snapshot"
        decimal unit_price "snapshot"
        int quantity
        decimal line_total
    }
    reward {
        bigint id PK
        varchar name UK
        varchar description
        varchar discount_type "PERCENT or FIXED"
        decimal discount_value
        decimal min_invoice_amount
        int points_required
        int stock_quantity
        int validity_days
        varchar status "ACTIVE or INACTIVE"
        bigint version "optimistic lock"
    }
    voucher {
        bigint id PK
        varchar code UK "random UUID, non-sequential"
        bigint reward_id FK
        bigint member_id FK
        varchar discount_type "snapshot"
        decimal discount_value "snapshot"
        decimal min_invoice_amount "snapshot"
        varchar status "ACTIVE PENDING_USE USED EXPIRED CANCELLED"
        timestamp issued_at
        timestamp expiry_date
        bigint invoice_id FK "lock or usage"
        timestamp locked_at
        timestamp lock_expires_at
        timestamp used_at
        bigint cancelled_by FK
    }
    token_denylist {
        bigint id PK
        varchar jti UK
        timestamp expires_at
        timestamp created_at
    }
    audit_log {
        bigint id PK
        bigint actor_id FK
        varchar action
        varchar reason
        varchar entity_type
        bigint entity_id
        json old_value
        json new_value
        timestamp created_at
    }
    system_config {
        varchar config_key PK
        varchar config_value 
        bigint updated_by
        timestamp updated_at
    }

    store |o--o{ user_account : "staff assigned"
    store ||--o{ invoice : "sold at"
    user_account ||--o| member : "is customer"
    user_account ||--o{ refresh_token : "owns"
    user_account ||--o{ invoice : "cashier"
    user_account ||--o{ audit_log : "actor"
    membership_tier ||--o{ member : "current tier"
    member ||--o{ tier_history : "has"
    membership_tier ||--o{ tier_history : "to tier"
    member ||--|| wallet : "has"
    wallet ||--o{ ledger : "entries"
    ledger ||--o{ ledger_allocation : "spend side"
    ledger ||--o{ ledger_allocation : "earn lot side"
    ledger |o--o| ledger : "EXPIRE row refs lot"
    member ||--o{ invoice : "buys"
    member ||--o{ idempotency_key : "has"
    invoice ||--|{ invoice_item : "contains"
    product ||--o{ invoice_item : "sold as"
    product_category ||--o{ product : "groups"
    product_category |o--o{ earning_rule : "condition"
    earning_rule ||--o{ invoice_rule_hit : "matched"
    invoice ||--o{ invoice_rule_hit : "explains points"
    invoice |o--o| ledger : "EARN row"
    voucher |o--|| ledger : "REDEEM row"
    reward ||--o{ voucher : "issued as"
    member ||--o{ voucher : "owns"
    invoice |o--o| voucher : "locks or uses"
```