# Retail Loyalty & Reward Points Management System

A web-based customer loyalty and reward points management system designed for retail chains — Graduation Thesis, University of Information Technology, Vietnam National University Ho Chi Minh City (UIT - VNU-HCM).

|                |                                              |
| -------------- | -------------------------------------------- |
| **Author**     | Nguyen Hoang Quoc Huy — Student ID: 24520678 |
| **Supervisor** | M.Sc. Vo Tuan Kiet                           |
| **Status**     | 🚧 In Development                            |

---

## 1. Overview & System Scope

The platform enables retail store chains to manage customer loyalty programs: member registration and identification, rule-based point earning, multi-tiered memberships (Silver / Gold / Diamond), point redemption for discount vouchers, and an immutable audit-ready point transaction journal.

> **Scope Boundary:** The system is exclusively designed for registered chain members. Walk-in / guest purchases are strictly out of scope (`Invoice.member_id` is mandatory and non-null; no anonymous guest invoices are permitted).

---

## 2. Core Architectural Highlights

- **Dual-Model Ledger & Wallet:**
  - **Point Ledger (`ledger`):** An immutable, append-only financial journal (`EARN`, `REDEEM`, `EXPIRE`) serving as the authoritative single source of truth.
  - **Point Wallet (`wallet`):** A high-performance balance cache protected by optimistic locking (`@Version`) to safeguard against concurrent transaction race conditions.
- **FIFO Point Expiry (BR-01):**
  - Each point-earning transaction creates an `EARN` lot with an `expires_at` timestamp (default: 12 months).
  - Point spending consumes lots with the earliest expiration date first, tracked in the append-only `ledger_allocation` table.
  - An automated scheduled job identifies expired lots and posts idempotent `EXPIRE` entries.
- **Draft Invoice Lifecycle & POS Operations (BR-02):**
  - Cashiers identify members via QR token **before** adding line items.
  - Invoices progress through a formal lifecycle: `DRAFT` &rarr; `PAID` or `CANCELLED`.
  - Applying a voucher to a draft invoice transitions it to `PENDING_USE` with an atomic lock and TTL (default 15 minutes).
  - Payment confirmation updates the invoice to `PAID`, triggers the Rule Engine on `grossTotal`, applies the tier multiplier, executes a single final floor rounding, posts an `EARN` ledger entry, burns the voucher to `USED`, updates the wallet cache, and evaluates tier advancement.
  - Cancelling the draft invoice immediately releases the voucher back to `ACTIVE`.
- **Idempotency & Concurrency Guarantees:**
  - Point redemption (`POST /rewards/{id}/redeem`) requires a client-generated UUID `Idempotency-Key` header to prevent duplicate redemption.

---

## 3. Technology Stack

| Layer                        | Technology                                                                                          |
| ---------------------------- | --------------------------------------------------------------------------------------------------- |
| **Backend**                  | Java 17+, Spring Boot, Spring Data JPA, Spring Security                                             |
| **Security & Auth**          | Stateless JWT (Access & Refresh tokens) with per-request account and store active status validation |
| **Frontend**                 | React, TypeScript, Redux Toolkit / React Query                                                      |
| **Database**                 | PostgreSQL 16                                                                                       |
| **Distributed Lock / Cache** | Redis + Redisson (distributed locking and caching)                                                  |
| **Scaffolding**              | [JHipster](https://www.jhipster.tech/) (Monolithic architecture)                                    |
| **Build Tool**               | Apache Maven                                                                                        |
| **Testing**                  | JUnit 5, Mockito, Cypress                                                                           |
| **CI / CD**                  | GitHub Actions                                                                                      |
| **Containerization**         | Docker, Docker Compose                                                                              |

---

## 4. Role-Based Access Control (4 Roles)

| Role            | Responsibilities & Access                                                                                                                                                                                                                                                                                                 |
| --------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `CUSTOMER`      | Self-service registration via email OTP; view personal profile & QR identification token; monitor available point balance & ledger history; browse active reward catalog; redeem points for vouchers; view owned vouchers & purchase invoice history.                                                                     |
| `CASHIER`       | Physical store POS operations: identify member via QR scan; initiate draft invoices; add, update, and remove line items; validate and apply vouchers; confirm payments; cancel draft invoices. Scoped strictly to the cashier's assigned store branch.                                                                    |
| `STORE_MANAGER` | Store branch management: create, update, lock, and unlock Cashier accounts within their assigned store branch.                                                                                                                                                                                                            |
| `ADMIN`         | System-wide governance: store branch setup; store manager account management; product catalog & categories; earning rule configuration; reward catalog inventory & voucher management; membership tier thresholds & multipliers; business reports (revenue, points, tier distribution); system configuration; audit logs. |

---

## 5. End-to-End Business Flows

| Flow       | Name                                     | Description                                                                                                                                                                                                                                                                                                                                |
| ---------- | ---------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| **Flow A** | **Member Registration & Identification** | Customer self-registers via email with OTP verification. The system generates a unique opaque QR token, initializes a Wallet with 0 balance, and assigns the default Silver tier. Member presents the QR token at store checkouts.                                                                                                         |
| **Flow B** | **Sales Invoicing & Point Accumulation** | Cashier scans customer QR first &rarr; creates draft invoice &rarr; adds products. On payment confirmation, the Rule Engine evaluates all active rules matching categories and timeframes, applies the member's tier multiplier, floors the result, posts an `EARN` ledger entry, updates the wallet cache, and checks for tier promotion. |
| **Flow C** | **Tier Evaluation & Progression**        | Member spending is evaluated post-invoice and through periodic end-of-day jobs against configured tier thresholds (Silver &ge; 0 VND, Gold &ge; 5,000,000 VND, Diamond &ge; 20,000,000 VND). Upgrades, downgrades, and re-evaluations are logged in `tier_history`.                                                                        |
| **Flow D** | **Point Redemption for Vouchers**        | Customer selects a reward from the catalog. The system executes an atomic transaction lock on the wallet and reward stock, validates balance, decrements stock, deducts points via `REDEEM` ledger entry (consuming earliest-expiring lots via FIFO), and generates a unique voucher code. Supported by idempotency key protection.        |
| **Flow E** | **Voucher Application at POS**           | Customer provides a voucher code at checkout. Cashier applies the voucher to the draft invoice &rarr; system validates ownership and moves voucher to `PENDING_USE` with a 15-minute lock TTL &rarr; applies discount. On payment, voucher is marked `USED`. On invoice cancellation, the lock is released immediately.                    |
| **Flow F** | **Administration, Audit & Reporting**    | Admin manages master data (stores, staff, products, rules, rewards, tiers). Privileged operations generate immutable `audit_log` records. Reports provide insight into paid revenue, point issuance and redemption rates, and tier demographics.                                                                                           |

---

## 6. Local Setup & Getting Started

### Prerequisites

- Java Development Kit (JDK) 17 or higher
- Node.js (v18+ or v20+) and npm
- Docker and Docker Compose
- Git

### Installation Steps

**Yêu cầu trước khi bắt đầu:**
- JDK 17
- Node.js 20.x
- Docker & Docker Compose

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

## 7. Git Workflow & Branching Model

The project adheres to **GitHub Flow**:

- `main`: Production-ready, fully tested branch. Direct commits to `main` are strictly forbidden.
- `feature/<name>`, `fix/<name>`, `chore/<name>`, `docs/<name>`: Dedicated branches branched from `main` and merged via Pull Request.
- All Pull Requests require passing CI checks (build, checkstyle, lint, unit tests) and peer review before merging with **Squash and merge**.

For comprehensive guidelines, commit conventions, and checklist, refer to [`CONTRIBUTING.md`](CONTRIBUTING.md).

---

## 9. License

This project is licensed under the MIT License — see the [`LICENSE`](LICENSE) file for details.
