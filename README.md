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

## 5. End-to-End Business Flows

| Flow       | Name                                     | Description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                   |
| ---------- | ---------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Flow A** | **Member Registration & Identification** | Customer submits registration (`POST /auth/register`), storing a pending record in `otp_verification` (no `user_account` created yet). Upon OTP verification (`POST /auth/verify-otp`), the system atomically creates the active `user_account`, generates a `member` with a unique opaque QR token and default Silver tier, initializes a `wallet` (`balance_cache = 0`), and issues JWT tokens.                                                                                                                             |
| **Flow B** | **Sales Invoicing & Point Accumulation** | Cashier identifies customer via QR/identifier (`POST /members/identify`) &rarr; creates draft invoice (`POST /invoices`) &rarr; adds products (snapshotting name, category, and unit price). On payment confirmation (`POST /invoices/{id}/confirm`), the system finalizes any applied voucher (`USED`) and net `total`, runs the Rule Engine on **`grossTotal`**, applies the tier multiplier with a single final floor, posts an `EARN` entry (if `points > 0`), updates the wallet, and checks for immediate tier upgrade. |
| **Flow C** | **Tier Evaluation & Progression**        | Accumulated **net paid spending (`SUM(invoice.total)`)** on `PAID` invoices within `evaluation_months` is evaluated against configured thresholds (e.g., Silver &ge; 0 VND, Gold &ge; 5,000,000 VND, Diamond &ge; 15,000,000 VND). Post-invoice checks trigger immediate `UPGRADE`s only; periodic end-of-day jobs handle `DOWNGRADE`s and threshold-change `REEVALUATION`s, logging all transitions in `tier_history`.                                                                                                       |
| **Flow D** | **Point Redemption for Vouchers**        | Customer selects an active reward (`POST /rewards/{id}/redeem` with `Idempotency-Key`). Inside a wallet `FOR UPDATE` lock, the system checks idempotency first, then validates active reward status, point balance, and stock, deducts points, decrements stock, issues an `ACTIVE` voucher (with discount/min-amount snapshots), records a `REDEEM` ledger entry, and allocates points against earliest-expiring `EARN` lots (FIFO).                                                                                         |
| **Flow E** | **Voucher Application at POS**           | Customer provides a voucher code at checkout. Cashier applies it (`POST /invoices/{id}/voucher`) &rarr; system validates ownership and `grossTotal >= minInvoiceAmount`, atomically locking the voucher to `PENDING_USE` (15-minute TTL). Vouchers can be replaced (`replace: true`), manually removed, or auto-released if item edits drop `grossTotal` below `minInvoiceAmount`. Marked `USED` on payment or released to `ACTIVE` on cancellation.                                                                          |
| **Flow F** | **Administration, Audit & Reporting**    | Admin manages global master data; Store Manager manages branch cashiers. High-impact changes (deactivating stores with staff, deactivating rule-linked categories, editing tier thresholds) require two-step confirmation (`409 CONFIRMATION_REQUIRED` &rarr; `confirm: true`), and entities with history cannot be hard-deleted. Privileged actions and security violations write to append-only `audit_log`. Reports cover Revenue (`ADMIN` & `STORE_MANAGER`), Points (`ADMIN`), and Tiers (`ADMIN`).                      |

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
