# Retail Loyalty & Reward Points Management System — API Specification

> **Version:** 1.1
> **Base URL:** `/api/v1`
> **Currency:** Vietnamese Dong (VND), whole numbers
> **Business timezone:** `Asia/Ho_Chi_Minh` (UTC+07:00)

---

## Global Conventions

### Authentication

All secured endpoints require a valid JWT in the `Authorization` header:

```
Authorization: Bearer <accessToken>
```

The access token (lifetime 15–30 minutes) contains these claims:

| Claim      | Present for                | Notes                                                                            |
| ---------- | -------------------------- | -------------------------------------------------------------------------------- |
| `userId`   | all roles                  | `user_account.id`                                                                |
| `role`     | all roles                  | `CUSTOMER`, `CASHIER`, `STORE_MANAGER`, `ADMIN`                                  |
| `storeId`  | `CASHIER`, `STORE_MANAGER` | `null` for Customer and Admin                                                    |
| `memberId` | `CUSTOMER`                 | `member.id`, fixed for the life of the account. **Never read from client input** |

The refresh token is longer-lived (for example 7 days), stored hashed, and revoked on logout or account lock.

**Per-request checks (auth filter).** On every secured request the server loads the account and rejects the call with `403 ACCOUNT_LOCKED` if `status = LOCKED`. For `CASHIER` and `STORE_MANAGER` it also rejects with `403 STORE_INACTIVE` if the store is `INACTIVE`. This is why a lock takes effect immediately without a token denylist.

### Content Type

All requests and responses use `Content-Type: application/json` unless noted.

### Naming

All JSON field names and query parameters use **camelCase**. Database column names (snake_case) are never exposed. Enumerations are returned as stable codes (for example `PENDING_USE`); the client translates them to display text.

### Dates and Times

- Timestamps are ISO 8601 in UTC (`2026-10-05T08:30:00Z`).
- Dates (`from`, `to`, `validFrom`, `validTo`) are `YYYY-MM-DD`, interpreted in the business timezone. `to` and `validTo` are **inclusive** (end of that day).
- Clock times (`timeFrom`, `timeTo`) are `HH:mm` in the business timezone. If `timeFrom` is later than `timeTo`, the window wraps past midnight (for example 22:00–02:00).
- "Day", "month" and "quarter" buckets in reports use the business timezone.

### Standard Error Response

```json
{
  "error": {
    "code": "ERROR_CODE",
    "message": "Human-readable description",
    "details": [{ "field": "email", "issue": "Invalid email format" }]
  }
}
```

For business-rule failures, `details` may carry structured data (for example `{ "reason": "EXPIRED", "expiredOn": "2026-09-01" }`).

### Standard Pagination

List endpoints marked **paginated** accept `page` (default 1) and `size` (default 20, maximum 100), and return:

```json
{
  "data": [],
  "pagination": { "page": 1, "size": 20, "totalElements": 100, "totalPages": 5 }
}
```

### Optimistic Locking (`version`)

Every editable record that is protected by optimistic locking (`reward`, `membershipTier`, `earningRule`) exposes a numeric `version` in its `GET` representation. Update requests (`PUT`, and `PATCH` where stated) **must echo the `version` the client read**. If it no longer matches, the server returns `409 VERSION_CONFLICT` and the client must reload. Successful updates return the full updated record with the new `version`.

### Two-Step Confirmation

When an action needs explicit confirmation (store deactivation with staff, category deactivation used by rules, tier changes affecting members), the first request without `"confirm": true` returns:

```
409 CONFIRMATION_REQUIRED
```

with `details` describing the impact (counts, names). Repeating the request with `"confirm": true` in the **request body** performs the change. A request without `confirm` never changes data.

### Idempotency

`POST /rewards/{id}/redeem` requires an `Idempotency-Key` header (a client-generated UUID). The server stores `(key, memberId, response)` with a unique constraint for 24 hours. A repeated key returns the stored response with `200 OK` and does not deduct points again. A missing header returns `400 IDEMPOTENCY_KEY_REQUIRED`.

Invoice confirmation is idempotent by design (see 4.7).

### Rate Limiting

Excess requests return `429 TOO_MANY_REQUESTS` with a `Retry-After` header. Limits apply per IP and per account to: `/auth/login`, `/auth/verify-otp`, `/auth/resend-otp`, `/members/identify`, and `/invoices/{id}/voucher`.

### Common HTTP Status Codes

| Code  | Name                  | Usage                                                                                    |
| ----- | --------------------- | ---------------------------------------------------------------------------------------- |
| `200` | OK                    | Successful read or update, or replay of an idempotent request                            |
| `201` | Created               | Resource successfully created                                                            |
| `204` | No Content            | Successful delete, no body                                                               |
| `400` | Bad Request           | Validation error or malformed input                                                      |
| `401` | Unauthorized          | Missing, invalid, or expired JWT                                                         |
| `403` | Forbidden             | Insufficient role, ownership or scope violation, account locked or unverified            |
| `404` | Not Found             | Resource does not exist                                                                  |
| `409` | Conflict              | Duplicate key, insufficient balance, stale version, confirmation required, invalid state |
| `429` | Too Many Requests     | Rate limit or OTP attempt limit exceeded                                                 |
| `500` | Internal Server Error | Unexpected failure; transaction rolled back                                              |

### Ownership and Security Logging

- Customer endpoints under `/my` and `/wallet` always filter by the `memberId` claim.
- When a record exists but belongs to someone else (another customer, another store, another cashier's draft), the server responds `403 FORBIDDEN` and inserts an `audit_log` entry (`SECURITY_VIOLATION`).

### Role-Based Access Matrix

| Domain                                                                        | Customer | Cashier |     Store Manager      |  Admin  |
| ----------------------------------------------------------------------------- | :------: | :-----: | :--------------------: | :-----: |
| Authentication                                                                |    ✔     |    ✔    |           ✔            |    ✔    |
| Registration                                                                  |    ✔     |    —    |           —            |    —    |
| Customer dashboard (`/me`, `/wallet`, `/my/*`, `/membership/tier`, `/ledger`) |    ✔     |    —    |           —            |    —    |
| Rewards browsing and redemption                                               |    ✔     |    —    |           —            |    —    |
| POS operations (identify, invoices, vouchers, product search)                 |    —     |    ✔    |           —            |    —    |
| Cashier account management                                                    |    —     |    —    |     ✔ (own store)      |    —    |
| Stores, Store Manager accounts                                                |    —     |    —    |           —            |    ✔    |
| Products, categories                                                          |    —     |    —    |           —            |    ✔    |
| Earning rules                                                                 |    —     |    —    |           —            |    ✔    |
| Rewards and voucher administration                                            |    —     |    —    |           —            |    ✔    |
| Membership tiers                                                              |    —     |    —    |           —            |    ✔    |
| System configuration, audit log                                               |    —     |    —    |           —            |    ✔    |
| Reports                                                                       |    —     |    —    | ✔ (own store, revenue) | ✔ (all) |

---

## 1. Authentication

### 1.1 POST `/auth/login`

**Description:** Authenticates any user and returns JWT tokens.
**Auth:** Public

**Request Body:**

| Field      | Type   | Required | Description          |
| ---------- | ------ | -------- | -------------------- |
| `email`    | string | Yes      | User's email address |
| `password` | string | Yes      | User's password      |

**Success Response — `200 OK`:**

```json
{
  "accessToken": "eyJhbG...",
  "refreshToken": "dGhpcyBp...",
  "expiresIn": 1800,
  "role": "CUSTOMER"
}
```

**Error Responses:**

| Status | Code                  | Condition                                                       |
| ------ | --------------------- | --------------------------------------------------------------- |
| `401`  | `INVALID_CREDENTIALS` | Email not found or password mismatch                            |
| `403`  | `ACCOUNT_LOCKED`      | Account status is LOCKED (checked before password verification) |
| `429`  | `TOO_MANY_REQUESTS`   | Rate limit exceeded                                             |

**Business Rules:**

- Returns the same error for "email not found" and "wrong password" to prevent user enumeration.
- For `CUSTOMER`, the token includes `memberId`; for staff, `storeId`.
- Staff of an `INACTIVE` store receive `403 STORE_INACTIVE`.

---

### 1.2 POST `/auth/register`

**Description:** Starts customer self-registration and sends an OTP to the email.
**Auth:** Public

**Request Body:**

| Field      | Type   | Required | Validation           |
| ---------- | ------ | -------- | -------------------- |
| `name`     | string | Yes      | 2–100 characters     |
| `email`    | string | Yes      | Valid email format   |
| `password` | string | Yes      | Minimum 8 characters |

**Success Response — `200 OK`:**

```json
{
  "message": "OTP sent successfully. Please check your email.",
  "expiresInSeconds": 300
}
```

**Error Responses:**

| Status | Code               | Condition                              |
| ------ | ------------------ | -------------------------------------- |
| `400`  | `VALIDATION_ERROR` | Invalid name, email or password format |
| `409`  | `EMAIL_EXISTS`     | Email already registered               |

**Business Rules:**

- No `user_account` exists yet. The server stores a **pending registration** in `otp_verification`: `email`, `otp_hash`, `attempts = 0`, `expires_at` (5 minutes). A new request for the same email replaces the previous pending row.
- The OTP is sent through the Email Service.

---

### 1.3 POST `/auth/verify-otp`

**Description:** Verifies the OTP and completes registration.
**Auth:** Public

**Request Body:**

| Field   | Type   | Required | Description                 |
| ------- | ------ | -------- | --------------------------- |
| `email` | string | Yes      | Email used in registration  |
| `otp`   | string | Yes      | 6-digit code from the email |

**Success Response — `201 Created`:**

```json
{
  "accessToken": "eyJhbG...",
  "refreshToken": "dGhpcyBp...",
  "expiresIn": 1800,
  "user": {
    "id": 42,
    "memberId": 1234,
    "name": "Nguyen Van A",
    "email": "a@example.com",
    "role": "CUSTOMER",
    "qrCode": "opaque-token-xyz"
  }
}
```

**Error Responses:**

| Status | Code                    | Condition                                                                         |
| ------ | ----------------------- | --------------------------------------------------------------------------------- |
| `400`  | `INVALID_OTP`           | OTP does not match, or has expired or been consumed                               |
| `429`  | `OTP_ATTEMPTS_EXCEEDED` | Maximum attempts (for example 5) reached; the pending registration is invalidated |

**Business Rules:**

- On every wrong attempt `attempts` is incremented.
- On success, in one transaction: create `user_account` (role CUSTOMER, status ACTIVE, `email_verified = true`, using the stored name and password hash), create `member` with a unique random QR token and the default tier (Silver), create `wallet` (`balance_cache = 0`), mark the OTP consumed.

---

### 1.4 POST `/auth/resend-otp`

**Description:** Sends a new OTP for a pending registration.
**Auth:** Public

**Request Body:** `{ "email": "a@example.com" }`

**Success Response — `200 OK`:** same body as 1.2.

**Error Responses:**

| Status | Code                      | Condition                                            |
| ------ | ------------------------- | ---------------------------------------------------- |
| `404`  | `NO_PENDING_REGISTRATION` | No pending registration for this email               |
| `429`  | `TOO_MANY_REQUESTS`       | Resend cooldown (for example 60 seconds) not elapsed |

**Business Rules:** Generates a new OTP, resets `attempts` to 0 and extends `expires_at`.

---

### 1.5 POST `/auth/refresh`

**Description:** Exchanges a valid refresh token for a new access token.
**Auth:** Public

**Request Body:** `{ "refreshToken": "dGhpcyBp..." }`

**Success Response — `200 OK`:** the login response (same as 1.1)

**Error Responses:**

| Status | Code                    | Condition                         |
| ------ | ----------------------- | --------------------------------- |
| `401`  | `INVALID_REFRESH_TOKEN` | Unknown, expired or revoked token |
| `403`  | `ACCOUNT_LOCKED`        | Account is locked                 |

**Business Rules:** Refresh tokens are rotated: the presented token is revoked and a new one is returned. An expired access token returns `401 TOKEN_EXPIRED` so the client knows to call this endpoint.

---

### 1.6 POST `/auth/logout`

**Description:** Ends the current session. Revokes the refresh token and denylists the current access token.  
**Auth:** Refresh token in the body is the credential. The `Authorization` header is optional.

**Request Body:**

| Field          | Type    | Required | Description                                                      |
| -------------- | ------- | -------- | ---------------------------------------------------------------- |
| `refreshToken` | string  | Yes      | The current user's refresh token                                 |
| `allDevices`   | boolean | No       | `true` revokes all of the user's refresh tokens. Default `false` |

**Success Response — `204 No Content`**

**Error Responses:**

| Status | Code                   | Condition                                                |
| ------ | ---------------------- | -------------------------------------------------------- |
| `400`  | `VALIDATION_ERROR`     | `refreshToken` is missing                                |
| `403`  | `TOKEN_OWNER_MISMATCH` | Refresh token and access token belong to different users |

**Business Rules:**

- The refresh token is looked up by its hash. Unknown, expired or already revoked tokens return `204` without changes (idempotent).
- If a valid access token is sent, its `user_id` must equal the refresh token's owner. A mismatch revokes nothing and is written to `audit_log`.
- Sets `refresh_token.revoked_at = NOW()`. With `allDevices = true`, sets it on every active token of the user.
- Inserts the access token's `jti` into `token_denylist` with `expires_at` equal to the token's own expiry. The auth filter rejects denylisted `jti` values on every request.
- Works with an expired access token, so a user can always log out.
- Inserts `audit_log` (action `LOGOUT`).
- The client must delete both tokens whatever the response.

---

## 2. Customer Dashboard

### 2.1 GET `/me`

**Description:** Returns the logged-in customer's profile and identification QR code (FR-12).
**Auth:** `CUSTOMER`

**Success Response — `200 OK`:**

```json
{
  "id": 42,
  "memberId": 1234,
  "name": "Nguyen Van A",
  "email": "a@example.com",
  "qrCode": "opaque-token-xyz",
  "tier": "Gold",
  "memberSince": "2026-01-15T08:00:00Z"
}
```

---

### 2.2 GET `/wallet/balance`

**Description:** Detailed point balances for the logged-in customer.
**Auth:** `CUSTOMER`

**Success Response — `200 OK`:**

```json
{
  "availableBalance": 5200,
  "totalEarned": 12000,
  "totalRedeemed": 6000,
  "totalExpired": 800
}
```

**Business Rules:**

- `memberId` comes from the JWT.
- All totals are positive magnitudes.
- `availableBalance` is read from `wallet.balance_cache`.

---

### 2.3 GET `/membership/tier`

**Description:** The customer's current tier, benefits, and upgrade or downgrade progress.
**Auth:** `CUSTOMER`

**Success Response — `200 OK`:**

```json
{
  "tier": {
    "id": 2,
    "name": "Gold",
    "rankOrder": 2,
    "pointMultiplier": 1.5,
    "benefits": "Free shipping, priority support, 1.5x points"
  },
  "progress": {
    "currentSpending": 7500000,
    "nextTierName": "Diamond",
    "nextTierThreshold": 15000000,
    "evaluationPeriodMonths": 12
  },
  "downgradeWarning": false
}
```

**Business Rules:**

- Spending is `SUM(invoice.total)` (amount actually paid) of `PAID` invoices in the current evaluation period.
- `downgradeWarning` is `true` when that spending is below the current tier's `threshold`.
- `nextTierName` and `nextTierThreshold` are `null` for the top tier.

---

### 2.4 GET `/ledger`

**Description:** Paginated point transaction history.
**Auth:** `CUSTOMER`

**Query Parameters:**

| Param  | Type   | Required | Default | Description                |
| ------ | ------ | -------- | ------- | -------------------------- |
| `page` | int    | No       | 1       | Page number                |
| `size` | int    | No       | 20      | Items per page (max 100)   |
| `type` | string | No       | —       | `EARN`, `REDEEM`, `EXPIRE` |
| `from` | date   | No       | —       | Start date                 |
| `to`   | date   | No       | —       | End date (inclusive)       |

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 501,
      "entryType": "EARN",
      "pointsDelta": 50,
      "expiresAt": "2027-10-05T08:30:00Z",
      "invoiceNo": "INV-20261005-001",
      "createdAt": "2026-10-05T08:30:00Z"
    },
    {
      "id": 498,
      "entryType": "REDEEM",
      "pointsDelta": -100,
      "voucherCode": "a3b8f1d2-...",
      "createdAt": "2026-10-04T14:20:00Z"
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 87, "totalPages": 5 }
}
```

**Error Responses:**

| Status | Code                 | Condition            |
| ------ | -------------------- | -------------------- |
| `400`  | `INVALID_DATE_RANGE` | `from` is after `to` |

---

### 2.5 GET `/my/vouchers`

**Description:** All vouchers owned by the logged-in customer with their effective status.
**Auth:** `CUSTOMER`

**Query Parameters:** `status` (optional: `ACTIVE`, `PENDING_USE`, `USED`, `EXPIRED`, `CANCELLED`), `page`, `size`. **Paginated**, newest first.

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 55,
      "code": "a3b8f1d2-...",
      "rewardName": "50K Off Next Purchase",
      "discountType": "FIXED",
      "discountValue": 50000,
      "minInvoiceAmount": 200000,
      "status": "ACTIVE",
      "issuedAt": "2026-09-20T10:00:00Z",
      "expiryDate": "2026-12-20T23:59:59Z"
    },
    {
      "id": 50,
      "code": "c7e9a4b1-...",
      "rewardName": "10% Discount",
      "discountType": "PERCENT",
      "discountValue": 10,
      "minInvoiceAmount": 500000,
      "status": "USED",
      "usedAt": "2026-09-25T15:30:00Z",
      "invoiceNo": "INV-20260925-042"
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 2, "totalPages": 1 }
}
```

**Business Rules:**

- `status` is the **effective** status, always an enum code: stored `ACTIVE` with `expiryDate` in the past is returned as `EXPIRED`; stored `PENDING_USE` whose `lock_expires_at` has passed is returned as `ACTIVE`.
- `PENDING_USE` and `CANCELLED` vouchers are returned without actionable detail; the UI shows "In use at checkout" and "Cancelled".
- `invoiceNo` and `usedAt` appear only for `USED`.

---

### 2.6 GET `/my/invoices`

**Description:** Paginated purchase history of the logged-in customer.
**Auth:** `CUSTOMER`

**Query Parameters:** `page`, `size`, `from` (date), `to` (date).

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 1001,
      "invoiceNo": "INV-20261005-001",
      "storeName": "Store ABC",
      "total": 450000,
      "pointsEarned": 50,
      "paidAt": "2026-10-05T08:30:00Z"
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 15, "totalPages": 1 }
}
```

**Error Responses:**

| Status | Code                 | Condition            |
| ------ | -------------------- | -------------------- |
| `400`  | `INVALID_DATE_RANGE` | `from` is after `to` |

**Business Rules:** Only `PAID` invoices, newest `paid_at` first. `pointsEarned` is read from the ledger EARN row (batched lookup, `0` when none exists), never recalculated.

---

### 2.7 GET `/my/invoices/{id}`

**Description:** Full detail of one invoice.
**Auth:** `CUSTOMER`

**Success Response — `200 OK`:**

```json
{
  "id": 1001,
  "invoiceNo": "INV-20261005-001",
  "storeName": "Store ABC",
  "paidAt": "2026-10-05T08:30:00Z",
  "items": [
    {
      "productName": "Premium Coffee",
      "categoryName": "Beverages",
      "unitPrice": 50000,
      "quantity": 3,
      "lineTotal": 150000
    }
  ],
  "grossTotal": 500000,
  "discountAmount": 50000,
  "voucher": {
    "code": "a3b8f1d2-...",
    "discountType": "FIXED",
    "discountValue": 50000
  },
  "total": 450000,
  "pointsEarned": 50
}
```

`voucher` is `null` when none was used.

**Error Responses:**

| Status | Code        | Condition                                                   |
| ------ | ----------- | ----------------------------------------------------------- |
| `403`  | `FORBIDDEN` | Invoice belongs to another customer (logged in `audit_log`) |
| `404`  | `NOT_FOUND` | Invoice does not exist, or is not `PAID`                    |

---

## 3. Rewards & Redemption

### 3.1 GET `/rewards`

**Description:** Lists rewards.
**Auth:** `CUSTOMER` (ACTIVE only), `ADMIN`

**Query Parameters:**

| Param          | Type   | Required | Default  | Description                                                           |
| -------------- | ------ | -------- | -------- | --------------------------------------------------------------------- |
| `status`       | string | No       | `ACTIVE` | `ACTIVE` or `INACTIVE`. Customers requesting `INACTIVE` receive `403` |
| `page`, `size` | int    | No       | —        | **Paginated**                                                         |

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 10,
      "name": "50K Discount Voucher",
      "description": "50,000 VND off on orders from 200,000 VND",
      "discountType": "FIXED",
      "discountValue": 50000,
      "minInvoiceAmount": 200000,
      "pointsRequired": 100,
      "stockQuantity": 50,
      "validityDays": 90,
      "status": "ACTIVE",
      "version": 7
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 1, "totalPages": 1 }
}
```

`version` is returned to `ADMIN` only.

---

### 3.2 POST `/rewards/{id}/redeem`

**Description:** Exchanges points for a voucher.
**Auth:** `CUSTOMER`
**Headers:** `Idempotency-Key: <uuid>` (required)

**Path Parameters:** `id` (long) — reward ID.

**Success Response — `201 Created`:**

```json
{
  "voucherId": 55,
  "voucherCode": "a3b8f1d2-7e4c-4a91-b6d3-9f1e2c8d5a7b",
  "expiryDate": "2027-01-03T23:59:59Z",
  "pointsSpent": 100
}
```

A replay with the same `Idempotency-Key` returns the same body with `200 OK`.

**Error Responses:**

| Status | Code                       | Condition                             |
| ------ | -------------------------- | ------------------------------------- |
| `400`  | `IDEMPOTENCY_KEY_REQUIRED` | Header missing                        |
| `404`  | `REWARD_NOT_FOUND`         | Reward ID invalid, or reward inactive |
| `409`  | `INSUFFICIENT_POINTS`      | Balance below `pointsRequired`        |
| `409`  | `OUT_OF_STOCK`             | Stock is 0                            |

**Business Rules (one DB transaction):**

1. Lock the wallet (`SELECT ... FOR UPDATE`, or version check).
2. Idempotency lookup, inside the lock and before any other check.
3. Re-validate balance and stock inside the lock.
4. Deduct points, decrement stock.
5. Insert the voucher (random unique code, status ACTIVE, expiry = now + `validityDays`, with snapshots of discount type, value and minimum amount and) and record the `Idempotency-Key` with the response snapshot.
6. Insert a `REDEEM` ledger row (negative delta, linked to the voucher).
7. Insert `ledger_allocation` rows consuming the **earliest-expiring** EARN lots first (BR-01).
8. Any failure rolls everything back; points are never lost.

---

## 4. POS Operations (Cashier)

All POS endpoints require role `CASHIER`. Every `/invoices/{id}...` endpoint verifies `invoice.store_id = JWT.storeId` **and** `invoice.cashier_id = JWT.userId`; otherwise `403 FORBIDDEN` is returned and logged. Calls from an `INACTIVE` store are rejected with `403 STORE_INACTIVE`.

### 4.1 POST `/members/identify`

**Description:** Identifies a member by QR code or manually typed identifier. Read-only preview (no invoice is created).
**Auth:** `CASHIER`

**Request Body:** `{ "identifier": "opaque-token-xyz" }`

**Success Response — `200 OK`:**

```json
{
  "memberId": 1234,
  "name": "Nguyen Van A",
  "tier": "Gold",
  "availablePoints": 4500
}
```

**Error Responses:**

| Status | Code                   | Condition                      |
| ------ | ---------------------- | ------------------------------ |
| `404`  | `MEMBER_NOT_FOUND`     | No member with this code       |
| `403`  | `ACCOUNT_LOCKED`       | Member's account is locked     |
| `403`  | `ACCOUNT_NOT_VERIFIED` | Member's email is not verified |
| `429`  | `TOO_MANY_REQUESTS`    | Rate limit exceeded            |

---

### 4.2 POST `/invoices`

**Description:** Creates a `DRAFT` invoice for an identified member (UC9 step 3).
**Auth:** `CASHIER`

**Request Body:** `{ "memberId": 1234 }`

**Success Response — `201 Created`:**

```json
{
  "id": 2001,
  "status": "DRAFT",
  "memberId": 1234,
  "storeId": 1,
  "items": [],
  "grossTotal": 0,
  "discountAmount": 0,
  "total": 0,
  "voucher": null
}
```

**Error Responses:**

| Status | Code                                      | Condition                            |
| ------ | ----------------------------------------- | ------------------------------------ |
| `404`  | `MEMBER_NOT_FOUND`                        | Member does not exist                |
| `403`  | `ACCOUNT_LOCKED` / `ACCOUNT_NOT_VERIFIED` | Member status re-checked at creation |

**Business Rules:** `storeId` and `cashierId` come from the JWT. The member's status is re-validated here, because it may have changed since the identify call.

---

### 4.3 GET `/products`

**Description:** Searches products for POS entry (also used by Admin).
**Auth:** `CASHIER`, `ADMIN`

**Query Parameters:**

| Param          | Type   | Required | Description                                                |
| -------------- | ------ | -------- | ---------------------------------------------------------- |
| `search`       | string | No       | Name or code (contains)                                    |
| `categoryId`   | long   | No       | Filter by category                                         |
| `status`       | string | No       | `ACTIVE` (default). `INACTIVE` is allowed for `ADMIN` only |
| `page`, `size` | int    | No       | **Paginated**                                              |

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 101,
      "code": "PRD-001",
      "name": "Premium Coffee",
      "price": 50000,
      "categoryId": 5,
      "categoryName": "Beverages",
      "status": "ACTIVE"
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 1, "totalPages": 1 }
}
```

---

### 4.4 POST `/invoices/{id}/items`

**Description:** Adds a line to a draft invoice (UC9 steps 4–6).
**Auth:** `CASHIER`

**Request Body:**

| Field       | Type | Required | Validation                 |
| ----------- | ---- | -------- | -------------------------- |
| `productId` | long | Yes      | Must exist and be `ACTIVE` |
| `quantity`  | int  | Yes      | ≥ 1                        |

**Success Response — `201 Created`:** the full invoice (same shape as 4.8) with recalculated totals.

**Error Responses:**

| Status | Code                | Condition                            |
| ------ | ------------------- | ------------------------------------ |
| `400`  | `INVALID_QUANTITY`  | Quantity below 1                     |
| `404`  | `NOT_FOUND`         | Product missing or inactive          |
| `409`  | `INVOICE_NOT_DRAFT` | Invoice is already PAID or CANCELLED |

**Business Rules:** The line stores snapshots of `productName`, `unitPrice` and `categoryId` at the time of adding. Adding the same product again increases the existing line's quantity.

---

### 4.5 PATCH `/invoices/{id}/items/{itemId}`

**Description:** Changes a line's quantity.
**Auth:** `CASHIER`

**Request Body:** `{ "quantity": 2 }`

**Success Response — `200 OK`:** full invoice. If a voucher is applied and the new subtotal falls below its `minInvoiceAmount`, the voucher is released automatically and the response contains `"voucherRemoved": true` with a notice.

| Field            | Type    | Meaning                                                   |
| ---------------- | ------- | --------------------------------------------------------- |
| `voucherRemoved` | boolean | `true` only when this change released the voucher         |
| `notice`         | string  | text message when `voucherRemoved` is `true`, else `null` |

```json
{
  "id": 2001,
  "status": "DRAFT",
  "items": [
    { "id": 9001, "productId": 101, "quantity": 2, "lineTotal": 100000 }
  ],
  "grossTotal": 100000,
  "discountAmount": 0,
  "total": 100000,
  "voucher": null,
  "voucherRemoved": true,
  "notice": "Voucher removed: invoice no longer meets the minimum amount."
}
```

**Errors:** `400 INVALID_QUANTITY`, `404 NOT_FOUND`, `409 INVOICE_NOT_DRAFT`.

---

### 4.6 DELETE `/invoices/{id}/items/{itemId}`

**Description:** Removes a line.
**Auth:** `CASHIER`

**Success Response — `200 OK`:** full invoice, with the same automatic voucher release as 4.5.

**Errors:** `404 NOT_FOUND`, `409 INVOICE_NOT_DRAFT`.

---

### 4.7 POST `/invoices/{id}/confirm`

**Description:** Confirms payment: DRAFT → PAID, finalizes the voucher, awards points, evaluates the tier.
**Auth:** `CASHIER`

**Request Body:** none. Items, member and voucher come from the stored draft, never from the client.

**Success Response — `200 OK`:**

```json
{
  "invoiceNo": "INV-20261005-001",
  "grossTotal": 500000,
  "discountAmount": 50000,
  "totalPaid": 450000,
  "pointsEarned": 50,
  "newTier": null
}
```

| Field   | Type   | Nullable | Description                                                                               |
| ------- | ------ | -------- | ----------------------------------------------------------------------------------------- |
| newTier | string | Yes      | Name of the new tier (e.g. "Gold") when this invoice caused an upgrade. `null` otherwise. |

**Error Responses:**

| Status | Code                      | Condition                                                                                   |
| ------ | ------------------------- | ------------------------------------------------------------------------------------------- |
| `400`  | `EMPTY_ITEMS`             | Draft has no lines; it stays DRAFT                                                          |
| `404`  | `NOT_FOUND`               | Invoice does not exist                                                                      |
| `409`  | `VOUCHER_NO_LONGER_VALID` | Voucher lock expired or the voucher was taken; transaction rolled back, invoice stays DRAFT |
| `409`  | `INVOICE_CANCELLED`       | Invoice was cancelled                                                                       |

**Business Rules (single transaction):**

1. **Idempotent guard.** `UPDATE invoice SET status='PAID', paid_at=NOW() WHERE id=? AND status='DRAFT' AND store_id=? AND cashier_id=?`. If 0 rows are updated and the invoice is already `PAID`, return the stored result unchanged with `200` and credit nothing (UC9 A6). `ledger.invoice_id` also has a `UNIQUE` constraint as a backstop.
2. Recalculate totals from the stored lines.
3. If a voucher is applied, check it is still `PENDING_USE`, locked to this invoice and `lock_expires_at` not passed; set `USED`, `used_at`. Store `discountAmount` on the invoice.
4. **Points (Rule Engine), calculated on `grossTotal` (BR-02), before any voucher:**
   - Select rules with status ACTIVE, `validFrom ≤ today ≤ validTo`, and the time window containing `paid_at` (business timezone).
   - For each rule, `matchedAmount` is the sum of line totals in the rule's category (or the whole `grossTotal` when the category is null), and `rawPoints = matchedAmount / amountPerPoint` as a **decimal**. Do not round per rule.
   - `points = floor( Σ rawPoints × tier.pointMultiplier )`. The floor happens once, at the end (FR-16).
   - Store `invoice.multiplierSnapshot` and one `invoice_rule_hit` row per matched rule (`matchedAmount`, `rawPoints`).
5. If `points > 0`: update `wallet.balance_cache` and insert an `EARN` ledger row with `expires_at = paid_at + configured expiry months` (default 12). If `points = 0`, write no EARN row.
6. Tier evaluation: if `SUM(total)` of PAID invoices in the evaluation period reaches a higher tier's threshold, update `member.tier_id`, insert `tier_history`, and return `newTier`.

---

### 4.8 GET `/invoices/{id}`

**Description:** Reads a draft (or own paid) invoice.
**Auth:** `CASHIER`

**Success Response — `200 OK`:**

```json
{
  "id": 2001,
  "invoiceNo": null,
  "status": "DRAFT",
  "memberId": 1234,
  "items": [
    { "id": 9001, "productId": 101, "productName": "Premium Coffee", "categoryName": "Drinks"
      "unitPrice": 50000, "quantity": 10, "lineTotal": 500000 }
  ],
  "grossTotal": 500000,
  "discountAmount": 50000,
  "total": 450000,
  "voucher": { "id": 55, "code": "a3b8f1d2-...", "lockExpiresAt": "2026-10-05T08:45:00Z" }
}
```

---

### 4.9 POST `/invoices/{id}/voucher`

**Description:** Applies a voucher to a draft invoice and locks it (UC8). If the invoice already has a different voucher, the cashier can replace it in the same request by sending `replace: true`.
**Auth:** `CASHIER`

**Request Body:**

| Field         | Type    | Required | Description                                                                                                            |
| ------------- | ------- | -------- | ---------------------------------------------------------------------------------------------------------------------- |
| `voucherCode` | string  | Yes      | Code of the voucher to apply                                                                                           |
| `replace`     | boolean | No       | Default `false`. When `true`, a different voucher already on the invoice is swapped for the new one in one transaction |

```json
{ "voucherCode": "a3b8f1d2-...", "replace": false }
```

**Success Response — `200 OK`:**

```json
{
  "discountAmount": 50000,
  "newTotal": 450000,
  "lockExpiresAt": "2026-10-05T08:45:00Z",
  "replacedVoucherCode": null
}
```

`replacedVoucherCode` holds the code of the voucher that was released only when a replacement happened, otherwise `null`.

**Error Responses:**

| Status | Code                      | Condition                                                                                                                                 |
| ------ | ------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------- |
| `404`  | `VOUCHER_NOT_FOUND`       | Code does not exist                                                                                                                       |
| `400`  | `VOUCHER_UNAVAILABLE`     | Voucher not usable. `details.reason` is `USED`, `EXPIRED` (with `expiredOn`), `CANCELLED` or `IN_USE_ON_ANOTHER_INVOICE`                  |
| `403`  | `VOUCHER_OWNER_MISMATCH`  | Voucher belongs to a different customer                                                                                                   |
| `400`  | `BELOW_MIN_AMOUNT`        | `grossTotal` below `minInvoiceAmount`; `details.shortfall` gives the amount missing                                                       |
| `409`  | `VOUCHER_ALREADY_APPLIED` | The invoice already has a different voucher and `replace` is not `true`; `details.currentVoucherCode` gives the voucher currently applied |
| `409`  | `INVOICE_NOT_DRAFT`       | Invoice is not a draft                                                                                                                    |

**Business Rules:**

- The voucher owner must equal the invoice's member.
- **Discount:** FIXED = `discountValue`; PERCENT = `floor(grossTotal × discountValue / 100)`. The discount never exceeds `grossTotal`. `minInvoiceAmount` is compared with `grossTotal`.
- **Same voucher again:** applying the voucher that is already on the invoice returns the current result with `200` (idempotent), whatever the value of `replace`.
- **Different voucher, `replace` absent or `false`:** the request is rejected with `409 VOUCHER_ALREADY_APPLIED` and nothing changes. The client may ask the cashier to confirm and repeat the request with `replace: true`.
- **Different voucher, `replace: true`:** the new voucher goes through the same checks as a first application (owner, minimum amount, discount calculation, atomic lock). Everything below runs in **one transaction**:
  1. Lock the **new** voucher with the atomic statement below.
  2. If zero rows are updated, roll back and return `VOUCHER_UNAVAILABLE`. The current voucher stays applied and locked, so a failed replacement never leaves the invoice without a voucher.
  3. If one row is updated, release the **old** voucher (statement below), insert an `audit_log` row (action `VOUCHER_REPLACED`, old and new voucher), and commit.
- **Atomic lock.** Check and lock happen in one statement, so two cashiers cannot lock the same voucher:

```sql
UPDATE voucher
SET status = 'PENDING_USE', invoice_id = :invoiceId,
    locked_at = :now, lock_expires_at = :now + :ttl
WHERE id = :voucherId AND member_id = :memberId
  AND expiry_date > :now
  AND (status = 'ACTIVE'
       OR (status = 'PENDING_USE' AND lock_expires_at < :now));
```

Zero rows updated means rejection; the reason is then determined by reading the voucher. A stale `PENDING_USE` lock whose `lock_expires_at` has passed is released lazily by this condition (BR-02).

- **Release of the replaced voucher.** The guard on `invoice_id` makes sure only the voucher held by this invoice is released:

```sql
UPDATE voucher
SET status = 'ACTIVE', invoice_id = NULL,
    locked_at = NULL, lock_expires_at = NULL
WHERE id = :oldVoucherId AND invoice_id = :invoiceId
  AND status = 'PENDING_USE';
```

- The new voucher is locked before the old one is released, and both changes are in the same transaction, so no other session can lock the old voucher in between.
- `ttl` comes from `system_config`.

---

### 4.10 DELETE `/invoices/{id}/voucher`

**Description:** Removes the voucher and releases the lock.
**Auth:** `CASHIER`

**Success Response — `200 OK`:**

```json
{ "message": "Voucher released", "discountAmount": 0, "newTotal": 500000 }
```

**Business Rules:** Sets the voucher back to `ACTIVE` and clears `invoice_id`, `locked_at`, `lock_expires_at`. Returns `404 NO_VOUCHER_APPLIED` when none is applied.

---

### 4.11 POST `/invoices/{id}/cancel`

**Description:** Cancels a draft invoice (UC9 A7).
**Auth:** `CASHIER`

**Success Response — `200 OK`:** `{ "id": 2001, "status": "CANCELLED" }`

**Errors:** `409 INVOICE_NOT_DRAFT` (a PAID invoice cannot be cancelled here).

**Business Rules:** Sets `CANCELLED` and releases any applied voucher to `ACTIVE`. No points are credited. A scheduled job also cancels drafts older than `system_config` `invoice.draftTtlMinutes` and releases their vouchers.

---

## 5. Store Management — Cashier Accounts

All endpoints require `STORE_MANAGER` with an assigned `storeId`. Every `{id}` is checked against the manager's store; otherwise `403 FORBIDDEN` is returned and logged.

### 5.1 GET `/cashiers`

**Description:** Cashiers of the manager's store. **Paginated.**

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 20,
      "name": "Tran Van B",
      "email": "b@store.com",
      "status": "ACTIVE",
      "createdAt": "2026-06-15T09:00:00Z"
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 1, "totalPages": 1 }
}
```

---

### 5.2 POST `/cashiers`

**Description:** Creates a cashier in the manager's store.

**Request Body:**

| Field      | Type   | Required | Validation       |
| ---------- | ------ | -------- | ---------------- |
| `name`     | string | Yes      | 2–100 characters |
| `email`    | string | Yes      | Valid email      |
| `password` | string | Yes      | Min 8 characters |

**Success Response — `201 Created`:** `{ "id": 25, "name": "Le Thi C", "email": "c@store.com", "status": "ACTIVE" }`

**Errors:** `400 VALIDATION_ERROR`, `409 EMAIL_EXISTS`.

**Business Rules:** `storeId` is taken from the JWT, never from input. The password is BCrypt-hashed. Credentials are emailed to the cashier.

---

### 5.3 PATCH `/cashiers/{id}`

**Description:** Edits the cashier's name (UC10 A1).

**Request Body:** `{ "name": "Le Thi C" }`

**Success Response — `200 OK`:** the updated cashier. **Errors:** `400 VALIDATION_ERROR`, `403 FORBIDDEN`, `404 NOT_FOUND`.

---

### 5.4 PATCH `/cashiers/{id}/status`

**Description:** Locks or unlocks a cashier.

**Request Body:** `{ "status": "LOCKED" }` (`ACTIVE` or `LOCKED`)

**Success Response — `200 OK`:** `{ "id": 20, "status": "LOCKED" }`

**Errors:** `403 FORBIDDEN`, `404 NOT_FOUND`.

**Business Rules:** In one transaction: update status, revoke refresh tokens when locking, insert `audit_log`. The cashier's next request is rejected.

---

### 5.5 DELETE `/cashiers/{id}`

**Description:** Permanently deletes a cashier with no transaction history.

**Success Response — `204 No Content`**

**Errors:** `403 FORBIDDEN`, `404 NOT_FOUND`, `409 HAS_TRANSACTION_HISTORY` (suggest locking instead).

**Business Rules:** Inserts `audit_log` on success.

---

## 6. Admin — Stores

### 6.1 GET `/stores`

**Auth:** `ADMIN`. **Paginated.**

**Query Parameters:** `hasManager` (boolean; `false` returns unassigned stores), `status` (`ACTIVE`, `INACTIVE`), `page`, `size`.

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 1,
      "name": "Store ABC",
      "address": "123 Le Loi, Q1, HCM",
      "phone": "028-1234-5678",
      "status": "ACTIVE",
      "manager": { "id": 15, "name": "Pham Van D", "email": "d@company.com" },
      "cashierCount": 5,
      "createdAt": "2025-01-15T08:00:00Z"
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 1, "totalPages": 1 }
}
```

---

### 6.2 POST `/stores`

**Request Body:**

| Field          | Type   | Required |
| -------------- | ------ | -------- |
| `name`(unique) | string | Yes      |
| `address`      | string | Yes      |
| `phone`        | string | Yes      |
| `managerId`    | long   | No       |

**Success Response — `201 Created`:**

```json
{
  "id": 5,
  "name": "Store XYZ",
  "address": "123 Le Loi, Q1, HCM",
  "phone": "028-1234-5678",
  "status": "ACTIVE",
  "createdAt": "2026-10-06T09:18:00Z"
}
```

**Errors:** `400 VALIDATION_ERROR`, `409 DUPLICATE_NAME`, `409 MANAGER_ALREADY_ASSIGNED`, `404 MANAGER_NOT_FOUND`.

---

### 6.3 PUT `/stores/{id}`

**Request Body:** `name`, `address`, `phone` (all required).

**Success Response — `200 OK`:** the updated store (as POST).

**Errors:** `400 VALIDATION_ERROR`, `404 NOT_FOUND`, `409 DUPLICATE_NAME`.

---

### 6.4 PATCH `/stores/{id}/status`

**Request Body:**

| Field     | Type    | Required | Description                                                |
| --------- | ------- | -------- | ---------------------------------------------------------- |
| `status`  | string  | Yes      | `ACTIVE` or `INACTIVE`                                     |
| `confirm` | boolean | No       | Must be `true` when deactivating a store with active staff |

**Success Response — `200 OK`:** `{ "id": 1, "status": "INACTIVE" }`

**Errors:** `404 NOT_FOUND`; `409 CONFIRMATION_REQUIRED` with `details: { "activeManagers": 1, "activeCashiers": 5 }`.

**Business Rules:** Staff of an inactive store are rejected by the auth filter. Historical data is untouched. Inserts `audit_log`.

---

## 7. Admin — Store Manager Accounts

### 7.1 GET `/store-managers`

**Auth:** `ADMIN`. **Paginated.**

**Query Parameters:** `q` (search by name or email), `unassigned` (boolean), `status`, `page`, `size`.

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 15,
      "name": "Pham Van D",
      "email": "d@company.com",
      "status": "ACTIVE",
      "createdAt": "2025-01-15T08:00:00Z",
      "store": { "id": 1, "name": "Store ABC" }
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 1, "totalPages": 1 }
}
```

---

### 7.2 GET `/store-managers/{id}`

**Description:** Detail of one store manager.

**Success Response — `200 OK`:** the store manager object with the fields shown in 7.1 (without the data and pagination wrappers).

**Errors:** `404 NOT_FOUND`.

---

### 7.3 POST `/store-managers`

**Request Body:**

| Field      | Type   | Required | Description                                     |
| ---------- | ------ | -------- | ----------------------------------------------- |
| `name`     | string | Yes      | Full name                                       |
| `email`    | string | Yes      | Unique                                          |
| `password` | string | Yes      | Temporary password (same strength rules as 5.2) |
| `storeId`  | long   | No       | Store with no active manager                    |

**Success Response — `201 Created`:** the store manager object with the fields shown in 7.1 (without the data and pagination wrappers).

**Errors:** `400 VALIDATION_ERROR`, `409 EMAIL_EXISTS`, `409 STORE_ALREADY_HAS_MANAGER`, `404 STORE_NOT_FOUND`.

**Business Rules:** The uniqueness check and the insert happen in one transaction, and the store-has-no-manager rule is enforced by a database constraint so the race condition in UC13 cannot create two managers. Credentials are emailed.

---

### 7.4 PATCH `/store-managers/{id}/status`

**Request Body:** `{ "status": "LOCKED" }`

**Success Response — `200 OK`:** `{ "id": 15, "status": "LOCKED" }`

**Errors:** `404 NOT_FOUND`.

**Business Rules:** Locking revokes refresh tokens; the auth filter blocks the manager immediately. The store assignment is kept and its cashiers continue normally. Inserts `audit_log`.

---

### 7.5 PATCH `/store-managers/{id}`

**Description:** Changes the store assignment.

**Request Body:** `{ "storeId": 3 }` — a store ID, or `null` to unassign.

**Success Response — `200 OK`:** `{ "id": 15, "storeId": null, "message": "Manager unassigned from store" }`

**Errors:** `404 NOT_FOUND`, `404 STORE_NOT_FOUND`, `409 STORE_ALREADY_HAS_MANAGER`.

**Business Rules:** Inserts `audit_log` with old and new `storeId`.

---

## 8. Admin — Products & Categories

### 8.1 GET `/categories`

**Auth:** `ADMIN`. Optional `status`. Not paginated.

**Success Response — `200 OK`:**

```json
{
  "data": [
    { "id": 1, "name": "Beverages", "status": "ACTIVE" },
    { "id": 2, "name": "Snacks", "status": "ACTIVE" }
  ]
}
```

### 8.2 POST `/categories`

**Request Body:** `{ "name": "Electronics" }` (unique)

**Success Response — `201 Created`:** `{ "id": 3, "name": "Electronics", "status": "ACTIVE" }`

**Errors:** `400 VALIDATION_ERROR`, `409 DUPLICATE_NAME`.

### 8.3 PUT `/categories/{id}`

**Request Body:** `{ "name": "Drinks" }`

**Success Response — `200 OK`:** the updated category. **Errors:** `404 NOT_FOUND`, `409 DUPLICATE_NAME`.

### 8.4 PATCH `/categories/{id}/status`

**Request Body:** `{ "status": "INACTIVE", "confirm": false }`

**Success Response — `200 OK`:** `{ "id": 2, "status": "INACTIVE" }`

**Errors:** `404 NOT_FOUND`; `409 CONFIRMATION_REQUIRED` with `details: { "activeRules": ["Happy Hour Beverages"] }` when active earning rules reference the category and `confirm` is not `true`.

**Business Rules:** Inserts `audit_log`.

### 8.5 POST `/products`

**Request Body:**

| Field        | Type    | Required | Validation                |
| ------------ | ------- | -------- | ------------------------- |
| `code`       | string  | Yes      | Unique                    |
| `name`       | string  | Yes      |                           |
| `price`      | decimal | Yes      | > 0                       |
| `categoryId` | long    | Yes      | Existing, active category |

**Success Response — `201 Created`:** `{ "id": 101, "code": "PRD-001", "name": "Premium Coffee", "price": 50000, "status": "ACTIVE" }`

**Errors:** `400 VALIDATION_ERROR`, `409 DUPLICATE_CODE`.

### 8.6 PUT `/products/{id}`

**Request Body:** `code`, `name`, `price`, `categoryId` (all required).

**Success Response — `200 OK`:** the updated product. **Errors:** `400 VALIDATION_ERROR`, `404 NOT_FOUND`, `409 DUPLICATE_CODE`.

**Business Rules:** Price changes do not affect existing drafts' snapshots or paid invoices.

### 8.7 PATCH `/products/{id}/status`

**Request Body:** `{ "status": "INACTIVE" }`

**Success Response — `200 OK`:** `{ "id": 101, "status": "INACTIVE" }`

**Business Rules:** Inactive products cannot be added to new invoices. History is intact (snapshots). Inserts `audit_log`.

---

## 9. Admin — Earning Rules

### 9.1 GET `/earning-rules`

**Auth:** `ADMIN`. **Paginated.** Optional `status`.

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 2,
      "name": "Happy Hour Beverages",
      "amountPerPoint": 5000,
      "categoryId": 1,
      "categoryName": "Beverages",
      "timeFrom": "14:00",
      "timeTo": "17:00",
      "validFrom": "2026-10-01",
      "validTo": "2026-10-31",
      "status": "ACTIVE",
      "version": 3
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 1, "totalPages": 1 }
}
```

### 9.2 POST `/earning-rules`

**Request Body:**

| Field            | Type    | Required | Description                                            |
| ---------------- | ------- | -------- | ------------------------------------------------------ |
| `name`           | string  | Yes      | Rule name                                              |
| `amountPerPoint` | decimal | Yes      | > 0. VND per 1 point (10000 = 10,000 VND per point)    |
| `categoryId`     | long    | No       | `null` = whole invoice                                 |
| `timeFrom`       | time    | No       | `HH:mm`, business timezone. `null` = all day           |
| `timeTo`         | time    | No       | Required if `timeFrom` is set                          |
| `validFrom`      | date    | Yes      | First effective day                                    |
| `validTo`        | date    | Yes      | Last effective day (inclusive), not before `validFrom` |

**Success Response — `201 Created`:** the object in 9.1

**Errors:** `400 VALIDATION_ERROR`, `409 OVERLAPPING_RULE` (an active rule with identical conditions overlaps in date and time).

### 9.3 PUT `/earning-rules/{id}`

**Request Body:** the fields of 9.2 plus **`version`** (required).

**Success Response — `200 OK`:** the updated rule. **Errors:** `400`, `404 NOT_FOUND`, `409 OVERLAPPING_RULE`, `409 VERSION_CONFLICT`.

**Business Rules:** Inserts `audit_log`. Past invoices keep their `invoice_rule_hit` records.

### 9.4 PATCH `/earning-rules/{id}/status`

**Request Body:** `{ "status": "INACTIVE" }`

**Success Response — `200 OK`:** `{ "id": 2, "status": "INACTIVE" }`. Inserts `audit_log`.

### 9.5 DELETE `/earning-rules/{id}`

**Description:** Deletes a rule (FR-13).

**Success Response — `204 No Content`**

**Errors:** `404 NOT_FOUND`; `409 HAS_HISTORY` when `invoice_rule_hit` rows reference it (deactivate instead). Inserts `audit_log` on success.

---

## 10. Admin — Rewards & Vouchers

### 10.1 POST `/rewards`

**Request Body:**

| Field              | Type    | Required | Description                                  |
| ------------------ | ------- | -------- | -------------------------------------------- |
| `name`             | string  | Yes      | Unique                                       |
| `description`      | string  | No       | Marketing / display text                     |
| `discountType`     | string  | Yes      | `PERCENT` or `FIXED`                         |
| `discountValue`    | decimal | Yes      | > 0; for PERCENT at most 100                 |
| `minInvoiceAmount` | decimal | No       | Defaults to 0 (no minimum)                   |
| `pointsRequired`   | int     | Yes      | Positive                                     |
| `stockQuantity`    | int     | Yes      | ≥ 0 initial stock                            |
| `validityDays`     | int     | Yes      | Positive                                     |

**Success Response — `201 Created`:**

```json
{
  "id": 11,
  "name": "50K Discount Voucher",
  "description": "50,000 VND off on orders from 200,000 VND",
  "discountType": "FIXED",
  "discountValue": 50000,
  "minInvoiceAmount": 200000,
  "pointsRequired": 100,
  "stockQuantity": 50,
  "validityDays": 90,
  "status": "ACTIVE",
  "version": 0
}
```

**Errors:** `400 VALIDATION_ERROR`, `409 DUPLICATE_NAME`.

### 10.2 PUT `/rewards/{id}`

**Request Body:** the fields of 10.1 **except `stockQuantity`**, plus **`version`** (required). Stock changes only through 10.3, so every change is audited.

**Success Response — `200 OK`:** the updated reward. **Errors:** `400`, `404 NOT_FOUND`, `409 DUPLICATE_NAME`, `409 VERSION_CONFLICT`.

**Business Rules:** Applies to future redemptions only; issued vouchers keep their snapshot terms.

### 10.3 PATCH `/rewards/{id}/stock`

**Request Body:**

| Field     | Type   | Required | Description                     |
| --------- | ------ | -------- | ------------------------------- |
| `delta`   | int    | Yes      | Positive adds, negative removes |
| `reason`  | string | Yes      | e.g. "Restock", "Correction"    |
| `version` | long   | Yes      | Version read by the client      |

**Success Response — `200 OK`:** `{ "id": 10, "stockQuantity": 75, "previousQuantity": 50, "version": 8 }`

**Errors:** `400 VALIDATION_ERROR`, `404 NOT_FOUND`, `409 NEGATIVE_STOCK` (result would be below 0), `409 VERSION_CONFLICT`.

**Business Rules:** Inserts `audit_log` with old and new stock and the reason.

### 10.4 PATCH `/rewards/{id}/status`

**Request Body:** `{ "status": "INACTIVE" }`

**Success Response — `200 OK`:** `{ "id": 10, "status": "INACTIVE" }`

**Business Rules:** Inactive rewards are hidden and cannot be redeemed; issued vouchers stay valid. Inserts `audit_log`.

### 10.5 DELETE `/rewards/{id}`

**Success Response — `204 No Content`**

**Errors:** `404 NOT_FOUND`, `409 HAS_REDEMPTION_HISTORY` (deactivate instead). Inserts `audit_log` on success.

### 10.6 GET `/vouchers`

**Description:** Admin list of issued vouchers. **Paginated.**

**Query Parameters:** `rewardId`, `memberId`, `code`, `status` — all optional and combinable.

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 55,
      "code": "a3b8f1d2-...",
      "rewardName": "50K Discount Voucher",
      "memberName": "Nguyen Van A",
      "status": "ACTIVE",
      "issuedAt": "2026-09-20T10:00:00Z",
      "expiryDate": "2026-12-20T23:59:59Z"
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 1, "totalPages": 1 }
}
```

### 10.7 PATCH `/vouchers/{id}/cancel`

**Request Body:** `{ "reason": "Issued by mistake" }`

**Success Response — `200 OK`:** `{ "id": 55, "status": "CANCELLED" }`

**Errors:** `404 NOT_FOUND`; `409 VOUCHER_NOT_CANCELLABLE` unless the stored status is `ACTIVE` and not expired (`USED`, `PENDING_USE`, `EXPIRED` and `CANCELLED` are rejected).

**Business Rules:** Sets `CANCELLED` and `cancelled_by`. Inserts `audit_log`. **Points are not refunded.**

---

## 11. Admin — Membership Tiers

### 11.1 GET `/membership-tiers`

**Auth:** `ADMIN`. Ordered by `rankOrder`. Not paginated.

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 1,
      "name": "Silver",
      "rankOrder": 1,
      "threshold": 0,
      "pointMultiplier": 1.0,
      "evaluationMonths": 12,
      "benefits": "Basic rewards access",
      "isActive": true,
      "memberCount": 1250,
      "version": 2
    },
    {
      "id": 2,
      "name": "Gold",
      "rankOrder": 2,
      "threshold": 5000000,
      "pointMultiplier": 1.5,
      "evaluationMonths": 12,
      "benefits": "Free shipping, priority support, 1.5x points",
      "isActive": true,
      "memberCount": 340,
      "version": 4
    }
  ]
}
```

### 11.2 POST `/membership-tiers`

**Request Body:**

| Field              | Type    | Required | Validation                                                                                   |
| ------------------ | ------- | -------- | -------------------------------------------------------------------------------------------- |
| `name`             | string  | Yes      | Unique                                                                                       |
| `threshold`        | decimal | Yes      | VND spending to qualify                                                                      |
| `pointMultiplier`  | decimal | Yes      | > 0                                                                                          |
| `evaluationMonths` | int     | Yes      | Positive                                                                                     |
| `benefits`         | string  | Yes      |                                                                                              |
| `rankOrder`        | int     | No       | Position among tiers. If omitted, derived from `threshold` order. Other tiers are renumbered |

**Success Response — `201 Created`:** the created membership tier object (same fields as 11.1).

**Errors:** `400 VALIDATION_ERROR`, `409 DUPLICATE_NAME`.

**Business Rules:** The full resulting set must satisfy: Silver threshold = 0; thresholds strictly increasing with `rankOrder`; multipliers > 0 and non-decreasing. Inserts `audit_log`.

### 11.3 PUT `/membership-tiers/{id}`

**Request Body:**

| Field             | Type    | Required | Description                                         |
| ----------------- | ------- | -------- | --------------------------------------------------- |
| `threshold`       | decimal | Yes      |                                                     |
| `pointMultiplier` | decimal | Yes      |                                                     |
| `benefits`        | string  | Yes      |                                                     |
| `version`         | long    | Yes      | Version read by the client                          |
| `confirm`         | boolean | No       | Must be `true` to persist when members are affected |

**Success Response — `200 OK`:** the created membership tier object (same fields as 11.1).

**Errors:**

| Status | Code                    | Condition                                                                                 |
| ------ | ----------------------- | ----------------------------------------------------------------------------------------- |
| `400`  | `VALIDATION_ERROR`      | Invalid threshold order or multiplier                                                     |
| `404`  | `NOT_FOUND`             | Tier not found                                                                            |
| `409`  | `CONFIRMATION_REQUIRED` | Members would be affected and `confirm` is not `true`; `details: { "affectedCount": 12 }` |
| `409`  | `VERSION_CONFLICT`      | Stale `version`                                                                           |

**Business Rules:** A change does not re-tier members at save time. Members are re-evaluated by the end-of-day job, and also by the normal tier check after each paid invoice (UC9 step 13), which uses the current thresholds. affectedCount is the number of members whose tier would change under the new thresholds at the next evaluation. Inserts `audit_log`.

### 11.4 PATCH `/membership-tiers/{id}/status`

**Request Body:** `{ "isActive": false }`

**Success Response — `200 OK`:** `{ "id": 3, "isActive": false }`

**Errors:** `409 IS_BASE_TIER` (Silver cannot be deactivated), `404 NOT_FOUND`. Inserts `audit_log`.

### 11.5 DELETE `/membership-tiers/{id}`

**Success Response — `204 No Content`**

**Errors:** `409 IS_BASE_TIER`, `409 HAS_MEMBERS` (suggest deactivation), `404 NOT_FOUND`. Inserts `audit_log` on success.

---

## 12. Reports

### 12.1 GET `/reports/options`

**Auth:** `STORE_MANAGER`, `ADMIN`

**Success Response — `200 OK`:**

```json
{
  "reportTypes": ["REVENUE"],
  "storeFilter": [{ "id": 1, "name": "Store ABC" }]
}
```

| Role          | Report types                 | Store scope                     |
| ------------- | ---------------------------- | ------------------------------- |
| Store Manager | `REVENUE`                    | Own store only                  |
| Admin         | `REVENUE`, `POINTS`, `TIERS` | All stores, optionally filtered |

**Errors:** `400 NO_STORE_ASSIGNED` (Store Manager without a store; show "Contact Admin").

### 12.2 GET `/reports/{type}`

**Auth:** `STORE_MANAGER`, `ADMIN`

**Path Parameters:** `type` — `REVENUE`, `POINTS` or `TIERS`.

**Query Parameters:**

| Param      | Type   | Required | Description                                                                                             |
| ---------- | ------ | -------- | ------------------------------------------------------------------------------------------------------- |
| `from`     | date   | Yes      | Start date                                                                                              |
| `to`       | date   | Yes      | End date (inclusive); range must not exceed the configured maximum (`report.maxRangeDays`, default 365) |
| `groupBy`  | string | No       | `DAY` (default), `MONTH`, `QUARTER` (revenue)                                                           |
| `storeIds` | string | No       | Comma-separated IDs (Admin only)                                                                        |

**Success Response — `200 OK` (Revenue):**

```json
{
  "empty": false,
  "summary": {
    "totalRevenue": 500000000,
    "totalInvoices": 1500,
    "averageOrderValue": 333333
  },
  "series": [
    { "period": "2026-10-01", "revenue": 15000000, "invoiceCount": 45 }
  ],
  "byStore": [
    {
      "storeId": 1,
      "storeName": "Store ABC",
      "revenue": 300000000,
      "invoiceCount": 900
    }
  ],
  "excludedStores": []
}
```

**Success Response — `200 OK` (Points):**

```json
{
  "empty": false,
  "summary": {
    "totalEarned": 250000,
    "totalRedeemed": 80000,
    "redemptionRate": 0.32
  },
  "series": [{ "period": "2026-10-01", "earned": 8500, "redeemed": 2100 }]
}
```

**Success Response — `200 OK` (Tiers):**

```json
{
  "empty": false,
  "summary": { "totalMembers": 1635, "upgradeRate": 0.15 },
  "distribution": [
    { "tier": "Silver", "count": 1250, "percentage": 76.5 },
    { "tier": "Gold", "count": 340, "percentage": 20.8 },
    { "tier": "Diamond", "count": 45, "percentage": 2.7 }
  ]
}
```

When no data matches, the **same shape** is returned with `"empty": true`, zero summary values and empty arrays.

**Error Responses:**

| Status | Code                  | Condition                                                              |
| ------ | --------------------- | ---------------------------------------------------------------------- |
| `400`  | `INVALID_DATE_RANGE`  | `from` after `to`, or range too large                                  |
| `400`  | `INVALID_REPORT_TYPE` | Unknown type                                                           |
| `403`  | `REPORT_NOT_ALLOWED`  | Role may not view this type (Store Manager requesting POINTS or TIERS) |
| `403`  | `SCOPE_VIOLATION`     | Store Manager supplied a different store; logged in `audit_log`        |

**Business Rules:**

- A Store Manager's store always comes from the JWT.
- Revenue sums `invoice.total` where `status = 'PAID'`, bucketed by `paid_at` in the business timezone. Drafts and cancelled invoices are excluded.
- Points sums `ledger.points_delta` by type (EARN, REDEEM).
- `byStore` appears only when more than one store is in scope. For Admin, unknown or inactive IDs in `storeIds` are skipped and listed in `excludedStores` (UC17 A5).

---

## 13. System Administration

### 13.1 GET `/audit-logs`

**Description:** Admin views and filters the audit log (FR-36). **Paginated**, newest first.
**Auth:** `ADMIN`

**Query Parameters:** `actorId`, `action`, `entityType`, `entityId`, `from`, `to`, `page`, `size`.

**Success Response — `200 OK`:**

```json
{
  "data": [
    {
      "id": 9001,
      "actorId": 3,
      "actorName": "Admin One",
      "action": "TIER_UPDATED",
      "entityType": "membership_tier",
      "entityId": 2,
      "reason": null,
      "oldValue": { "threshold": 5000000 },
      "newValue": { "threshold": 6000000 },
      "createdAt": "2026-10-05T09:00:00Z"
    }
  ],
  "pagination": { "page": 1, "size": 20, "totalElements": 1, "totalPages": 1 }
}
```

The audit log is append-only; there is no update or delete endpoint.

### 13.2 GET `/system-config`

**Auth:** `ADMIN`

**Success Response — `200 OK`:**

```json
{
  "data": [
    { "key": "voucher.lockTtlMinutes", "value": "15" },
    { "key": "points.expiryMonths", "value": "12" },
    { "key": "invoice.draftTtlMinutes", "value": "120" },
    { "key": "report.maxRangeDays", "value": "365" }
  ]
}
```

### 13.3 PUT `/system-config/{key}`

**Request Body:** `{ "value": "20" }`

**Success Response — `200 OK`:** `{ "key": "voucher.lockTtlMinutes", "value": "20" }`

**Errors:** `400 VALIDATION_ERROR` (value not valid for the key), `404 NOT_FOUND` (unknown key).

**Business Rules:** Inserts `audit_log`. Changes affect future locks, drafts and EARN rows only.

---

## Global Exception Handling

| Condition                            | Behavior                                              |
| ------------------------------------ | ----------------------------------------------------- |
| Database connection error or timeout | Transaction rolled back, `500` returned               |
| Constraint violation                 | Transaction rolled back, `400` or `409` returned      |
| Unexpected exception                 | Transaction rolled back, `500` with a generic message |

```json
{
  "error": {
    "code": "INTERNAL_ERROR",
    "message": "Unable to complete the operation. Please try again later."
  }
}
```

> No partial changes are persisted: all write operations use database transactions.

---

## Appendix A — Changes from v1.0

| Area               | Change                                                                                                                                                                                                           |
| ------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Invoice flow       | Added draft lifecycle: create, add, change and remove items, read, confirm, cancel. `POST /invoices/confirm` replaced by `POST /invoices/{id}/confirm`                                                           |
| Points             | Examples corrected to the gross total (BR-02). Rounding changed to a single final floor (FR-16)                                                                                                                  |
| Optimistic locking | `version` exposed in reads and required in updates                                                                                                                                                               |
| Identity           | `memberId` added as a JWT claim. Registration pending data stored in `otp_verification`                                                                                                                          |
| New endpoints      | `/auth/resend-otp`, `/auth/refresh`, `/auth/logout`, `/me`, `/store-managers/{id}`, `PATCH /cashiers/{id}`, `DELETE /earning-rules/{id}`, `PATCH /membership-tiers/{id}/status`, `/audit-logs`, `/system-config` |
| POS                | Role limited to Cashier. Store and cashier ownership checks. `identify` moved to POST with the QR in the body                                                                                                    |
| Vouchers           | Atomic lock statement, lazy release of expired locks, specific failure reasons, one voucher per invoice, discount rounding and cap, cancel only when ACTIVE                                                      |
| Redemption         | `Idempotency-Key` required. Lots consumed earliest-expiring first (BR-01)                                                                                                                                        |
| Contract           | camelCase everywhere. Unified `CONFIRMATION_REQUIRED`. Enum codes instead of display text. Pagination on admin lists. Complete error tables. Timezone and date rules declared                                    |
| Reports            | Revenue filters PAID, `byStore` and `excludedStores` added, role denial is 403, one empty shape                                                                                                                  |
| Removed            | Ledger `ADJUST` filter (no requirement performs adjustments).                                                                                                                                                    |

## Appendix B — Follow-ups needed in other documents

- **ERD:** add `name` and `password_hash` to `otp_verification`; add a unique constraint on `ledger(reference_ledger_id, entry_type)` (BR-01) and on `ledger(invoice_id)`; remove `token_denylist`; add an idempotency-key table; enforce one active manager per store with a unique index.
- **UC2:** state that the account is created only after OTP verification, so UC7 A5 is a defensive check.
- **UC10 A2:** replace the denylist text with the per-request status check.
- **UC15:** minimum invoice amount is optional; `description` has no column.
- **BR-02:** the lock TTL cross-reference to FR-28 appears to be a typo, and the status name should be `ACTIVE`, not `AVAILABLE`.
- **Sequence diagrams:** update UC8 and UC9 to the draft endpoints in section 4, and UC6 to include the `Idempotency-Key`.
