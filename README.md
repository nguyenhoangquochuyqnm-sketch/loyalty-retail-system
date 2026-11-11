# Retail Loyalty & Reward Points Management System

A web-based customer loyalty and reward points management system designed for retail chains.

|            |                       |
| ---------- | --------------------- |
| **Author** | Nguyen Hoang Quoc Huy |
| **Status** | 🚧 In Development     |

---

## 1. Overview & System Scope

The platform enables retail store chains to manage customer loyalty programs: member registration and identification, rule-based point earning, multi-tiered memberships (Silver / Gold / Diamond), point redemption for discount vouchers, and an immutable audit-ready point transaction journal.

> **Scope Boundary:** The system is exclusively designed for registered chain members. Walk-in / guest purchases are strictly out of scope (`Invoice.member_id` is mandatory and non-null; no anonymous guest invoices are permitted).

---

## 2. Core Architectural Highlights

- **Dual-Model Ledger & Wallet:**
  - **Point Ledger (`ledger`):** An immutable, append-only financial journal (`EARN`, `REDEEM`, `EXPIRE`) serving as the authoritative single source of truth.
  - **Point Wallet (`wallet`):** A high-performance balance cache (`balance_cache`) protected by database row locking (`SELECT ... FOR UPDATE`) and optimistic locking (`@Version`) to safeguard against concurrent transaction race conditions.
- **FIFO Point Expiry (BR-01):**
  - Each point-earning transaction creates an `EARN` lot with an `expires_at` timestamp (default: 12 months).
  - Point spending consumes lots with the earliest expiration date first, tracked in the append-only `ledger_allocation` table.
  - An automated scheduled job identifies expired lots and posts idempotent `EXPIRE` entries (`UNIQUE (reference_ledger_id, entry_type)`).
- **Draft Invoice Lifecycle & POS Operations (BR-02):**
  - Cashiers identify members via QR scan or manual identifier entry (`POST /members/identify`, read-only preview) **before** creating a `DRAFT` invoice (`POST /invoices`, which re-validates member status) and adding line items (with product/category/price snapshots).
  - Invoices progress through a formal lifecycle: `DRAFT` &rarr; `PAID` or `CANCELLED`.
  - Applying a voucher to a draft invoice requires `grossTotal >= minInvoiceAmount` and transitions the voucher to `PENDING_USE` via an atomic SQL lock with a TTL (default 15 minutes; stale locks are lazily reclaimable).
  - If subsequent line item edits or removals drop `grossTotal` below `minInvoiceAmount`, the applied voucher is **automatically released** back to `ACTIVE`. Cashiers can also manually remove or atomically replace an applied voucher (`replace: true`).
  - **Payment confirmation (`POST /invoices/{id}/confirm`)** executes in a single transaction:
    1. Acquires an atomic idempotent state transition (`DRAFT` &rarr; `PAID`).
    2. Validates that the draft has line items and that any applied voucher lock is still valid (`PENDING_USE` and unexpired), burning the voucher to `USED` and finalizing `discountAmount` and net `total` (`grossTotal - discountAmount`).
    3. Evaluates the Rule Engine on **`grossTotal` (pre-discount)**, recording unrounded decimal `rawPoints` per matched rule (`invoice_rule_hit`) and `multiplier_snapshot`, then applies the member's tier multiplier and a **single final floor rounding** (`floor(Σ rawPoints × tier.pointMultiplier)`).
    4. If `points > 0`, posts an `EARN` ledger entry and updates `wallet.balance_cache` (no `EARN` row is written when `points == 0`).
    5. Evaluates immediate tier **upgrade** against accumulated net paid spending (`SUM(invoice.total)`).
  - Cancelling a draft invoice (`POST /invoices/{id}/cancel`) or exceeding `invoice.draftTtlMinutes` (scheduled cleanup, default 120 minutes) immediately transitions the draft to `CANCELLED` and releases any locked voucher back to `ACTIVE`.
- **Idempotency & Concurrency Guarantees:**
  - **Point Redemption (`POST /rewards/{id}/redeem`):** Requires a client-generated UUID `Idempotency-Key` header. Inside the wallet transaction lock, the idempotency key is checked **before** reward, balance, or stock validation so network retries safely replay the original `200 OK` snapshot (24-hour retention).
  - **Invoice Confirmation (`POST /invoices/{id}/confirm`):** Guarded by an atomic `status = 'DRAFT'` update and a `UNIQUE` constraint on `ledger.invoice_id`; repeated calls on an already-`PAID` invoice return the stored confirmation without re-crediting points.
  - **Optimistic Locking (`version`):** Enforced on mutable catalog and configuration entities (`reward`, `membership_tier`, `earning_rule`), returning `409 VERSION_CONFLICT` on stale updates.

---

## 3. Technology Stack

| Layer                        | Technology                                                                                                                       |
| ---------------------------- | -------------------------------------------------------------------------------------------------------------------------------- |
| **Backend**                  | Java 17+, Spring Boot, Spring Data JPA, Spring Security                                                                          |
| **Security & Auth**          | Stateless JWT (Access & rotated Refresh tokens), `token_denylist` (`jti`) on logout, and per-request account/store status checks |
| **Frontend**                 | React, TypeScript, Redux Toolkit / React Query                                                                                   |
| **Database**                 | PostgreSQL 16 (transactional ledger, row/optimistic locks, idempotency snapshots, and audit logs)                                |
| **Distributed Lock / Cache** | Redis + Redisson (rate limiting, caching, and distributed coordination)                                                          |
| **Scaffolding**              | [JHipster](https://www.jhipster.tech/) (Monolithic architecture)                                                                 |
| **Build Tool**               | Apache Maven                                                                                                                     |
| **Testing**                  | JUnit 5, Mockito, Cypress                                                                                                        |
| **CI / CD**                  | GitHub Actions                                                                                                                   |
| **Containerization**         | Docker, Docker Compose                                                                                                           |

---

## 4. Role-Based Access Control (4 Roles)

| Role            | Responsibilities & Access                                                                                                                                                                                                                                                                                                                                                            |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `CUSTOMER`      | Self-service registration via email OTP; view personal profile & QR identification token; monitor available point balance, tier progress/downgrade warnings & ledger history; browse active reward catalog; redeem points for vouchers; view owned vouchers & paid purchase invoice history.                                                                                         |
| `CASHIER`       | Physical store POS operations: identify member via QR scan or manual identifier; initiate draft invoices; search active products; add, update, and remove line items; validate, apply, replace, and remove vouchers; confirm payments; cancel draft invoices. Scoped strictly to the cashier's assigned store branch **and** their own draft invoices (`store_id` and `cashier_id`). |
| `STORE_MANAGER` | Store branch management: create, update, lock, unlock, and delete (if no invoice history) Cashier accounts within their assigned store branch; view store-scoped **Revenue Reports**.                                                                                                                                                                                                |
| `ADMIN`         | System-wide governance: store branch setup; Store Manager account management (max one active manager per store); product catalog & categories; earning rule configuration; reward catalog inventory & issued voucher cancellation; membership tier thresholds & multipliers; all business reports (revenue, points, tier distribution); system configuration; immutable audit logs.  |

---

## 5. End-to-End Business Flows & Feature Branches

| Flow          | Branch                               | Name & Scope (API Spec / UCs)                                                                  | Endpoints & Description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| :------------ | :----------------------------------- | :--------------------------------------------------------------------------------------------- | :--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Flow A** ✅ | `feature/flow-a-member-registration` | **Authentication & Member Registration**<br>_(Spec 1.1–1.6 / UC 1, 2, 20)_                     | `POST /auth/login`, `/auth/register`, `/auth/verify-otp`, `/auth/resend-otp`, `/auth/refresh`, `/auth/logout`.<br>Customer submits registration storing a pending record in `otp_verification`. Upon OTP verification, the system atomically creates the active `user_account`, generates a `member` with a unique opaque QR token and default Silver tier, initializes a `wallet` (`balance_cache = 0`), and issues JWT tokens.                                                                                                                                                                                                                                                                                                                                 |
| **Flow B** ✅ | `feature/flow-b-invoicing-ledger`    | **POS Invoicing, Voucher Checkout & Point Accumulation**<br>_(Spec 4.1–4.11 / UC 7, 8, 9)_     | `POST /members/identify`, `POST /invoices`, `GET /products`, `POST/PATCH/DELETE /invoices/{id}/items`, `POST/DELETE /invoices/{id}/voucher`, `POST /invoices/{id}/confirm`, `POST /invoices/{id}/cancel`, `GET /invoices/{id}`.<br>Cashier identifies customer via QR/identifier &rarr; creates `DRAFT` invoice &rarr; manages line items and applies/replaces/releases `PENDING_USE` vouchers (15-min lock TTL, `grossTotal >= minInvoiceAmount`). On confirmation (`PAID`), burns voucher to `USED`, evaluates Rule Engine on **`grossTotal`**, applies tier multiplier with a single floor rounding, posts `EARN` ledger entry, updates `wallet`, and checks immediate tier upgrade. Includes scheduled cleanup for stale drafts and expired FIFO point lots. |
| **Flow C** ✅ | `feature/flow-c-tier-evaluation`     | **Tier Evaluation, Progression & Admin Tier Management**<br>_(Spec 2.3, 11.1–11.5 / UC 4, 16)_ | `GET /membership/tier`, `GET/POST /membership-tiers`, `PUT /membership-tiers/{id}`, `PATCH /membership-tiers/{id}/status`, `DELETE /membership-tiers/{id}`.<br>Accumulated **net paid spending (`SUM(invoice.total)`)** on `PAID` invoices within `evaluation_months` is evaluated against configured thresholds. Post-invoice checks trigger immediate `UPGRADE`s; the daily midnight `TierEvaluationJob` handles `DOWNGRADE`s and threshold/status `REEVALUATION`s in `tier_history`. Admin CRUD enforces structural invariants, optimistic locking, and two-step confirmation (`409 CONFIRMATION_REQUIRED` with `affectedCount`).                                                                                                                             |
| **Flow D** ✅ | `feature/flow-d-reward-redemption`   | **Rewards & Voucher Redemption**<br>_(Spec 3.1–3.2, 10.1–10.7 / UC 6, 15)_                     | `GET /rewards`, `POST /rewards/{id}/redeem`, `POST/PUT/DELETE /rewards/{id}`, `PATCH /rewards/{id}/stock`, `PATCH /rewards/{id}/status`, `GET /vouchers`, `PATCH /vouchers/{id}/cancel`.<br>Customer redeems an active reward with `Idempotency-Key`. Inside a wallet `FOR UPDATE` lock, the system checks idempotency first, validates status, balance, and stock, deducts points, decrements stock, issues an `ACTIVE` voucher, records a `REDEEM` ledger entry, and allocates points against earliest-expiring `EARN` lots (FIFO). Admin manages reward inventory and cancels active vouchers with point refunds.                                                                                                                                             |
| **Flow E** ⏳ | `feature/customer-dashboard`         | **Customer Self-Service Dashboard**<br>_(Spec 2.1, 2.2, 2.4–2.7 / UC 3, 5, 18, 19)_            | `GET /me`, `GET /wallet/balance`, `GET /ledger`, `GET /my/vouchers`, `GET /my/invoices`, `GET /my/invoices/{id}`.<br>Customer views personal profile & QR token, current point balance with expiring-soon alerts, paginated point ledger history (`EARN`, `REDEEM`, `EXPIRE`), owned vouchers filtered by status, and paid purchase invoice history with line item & rule hit breakdowns.                                                                                                                                                                                                                                                                                                                                                                        |
| **Flow F** ⏳ | `feature/admin-catalog-rules`        | **Admin Catalog & Rule Engine**<br>_(Spec 8.1–8.7, 9.1–9.5 / UC 11, 12)_                       | `/categories` (`GET`, `POST`, `PUT`, `PATCH /status`), `/products` (`POST`, `PUT`, `PATCH /status`), `/earning-rules` (`GET`, `POST`, `PUT`, `PATCH /status`, `DELETE`).<br>Admin manages product categories (with two-step confirmation when deactivating categories linked to active earning rules), product catalog items, and point earning rules (optimistic locking, category/time-window filters, and audit logging).                                                                                                                                                                                                                                                                                                                                     |
| **Flow G** ⏳ | `feature/store-staff-management`     | **Store & Staff Management**<br>_(Spec 5.1–5.5, 6.1–6.4, 7.1–7.5 / UC 10, 13, 14)_             | `/stores` (`GET`, `POST`, `PUT`, `PATCH /status`), `/store-managers` (`GET`, `POST`, `PATCH`), `/cashiers` (`GET`, `POST`, `PATCH`, `DELETE`).<br>Admin manages store branches (with two-step confirmation when deactivating stores with assigned staff) and Store Manager accounts (at most one active manager per store). Store Managers manage Cashier accounts scoped strictly to their assigned branch.                                                                                                                                                                                                                                                                                                                                                     |
| **Flow H** ⏳ | `feature/reports-system-admin`       | **Reports & System Administration**<br>_(Spec 12.1–12.2, 13.1–13.3 / UC 17)_                   | `GET /reports/options`, `GET /reports/{type}`, `GET /audit-logs`, `GET /system-config`, `PUT /system-config/{key}`.<br>Generates analytical reports for Revenue (`ADMIN` & branch-scoped `STORE_MANAGER`), Points (`ADMIN`), and Tier distribution (`ADMIN`). Provides Admin read access to immutable `audit_log` records and runtime `system_config` management.                                                                                                                                                                                                                                                                                                                                                                                                |

---

## 6. System Documentation

Detailed specifications and design artifacts are located in the [`doc/`](doc/) directory:

- [**Database ERD (`doc/erd.md`)**](doc/erd.md) — Entity-Relationship Diagram covering all 21 database tables and relationships.
- [**Sequence Diagrams (`doc/sequencediagram.md`)**](doc/sequencediagram.md) — 20 end-to-end use case sequence diagrams across Customer, Cashier, Store Manager, and Admin actors, plus the global exception flow.
- [**API Specification (`doc/api_specification.md`)**](doc/api_specification.md) — REST API v1.1 contract (`/api/v1`), authentication & RBAC matrix, request/response schemas, error codes, and transactional business rules.

---

## 7. Local Setup & Getting Started

### Prerequisites

- Java Development Kit (JDK) 17 or higher
- Node.js (v20.x recommended) and npm
- Docker and Docker Compose
- Git

### Installation Steps

```bash
# 1. Clone the repository
git clone https://github.com/<your-username>/loyalty-retail-system.git
cd loyalty-retail-system

# 2. Install frontend dependencies
npm install

# 3. Spin up infrastructure services (PostgreSQL, Redis) via Docker Compose
docker compose -f src/main/docker/services.yml up -d

# 4. Launch backend application
./mvnw

# 5. Start the frontend development server (in a separate terminal)
npm start
```

Default access URLs:

- Client application: `http://localhost:9000`
- Backend API / Swagger UI: `http://localhost:8080/swagger-ui/index.html`

---

## 8. Git Workflow & Branching Model

The project adheres to **GitHub Flow**:

- `main`: Production-ready, fully tested branch. Direct commits to `main` are strictly forbidden.
- `feature/<name>`, `fix/<name>`, `chore/<name>`, `docs/<name>`: Dedicated branches branched from `main` and merged via Pull Request.
- All Pull Requests require passing CI checks (build, checkstyle, lint, unit tests) and peer review before merging with **Squash and merge**.

For comprehensive guidelines, commit conventions, and checklist, refer to [`CONTRIBUTING.md`](CONTRIBUTING.md).

---

## 9. License

This project is licensed under the MIT License — see the [`LICENSE`](LICENSE) file for details.
