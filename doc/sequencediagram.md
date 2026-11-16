# Sequence Diagrams — Retail Loyalty & Reward Points Management System

> **Note:** 20 use cases covering all actors: **Customer**, **Cashier**, **Store Manager**, and **Admin**.

---

## UC 1: Login

```mermaid
sequenceDiagram
    actor U as User (Any Role)
    participant UI as Login Page
    participant API as Auth API
    participant DB as Database
    participant JWT as JWT Service

    U->>UI: Enter email and password
    UI->>UI: Validate input format
    alt Empty or malformed input
        UI-->>U: Highlight fields with error
    else Valid format
        UI->>API: POST /auth/login {email, password}
        API->>DB: Find account by email
        alt Account not found
            API-->>UI: 401 "Incorrect email or password"
            UI-->>U: Display generic error
        else Account found
            DB-->>API: Return account record
            API->>API: Check account status
            alt Account LOCKED
                API-->>UI: 403 "Account has been locked"
                UI-->>U: Display locked message
            else Account ACTIVE
                API->>API: Verify password vs BCrypt hash
                alt Password mismatch
                    API-->>UI: 401 "Incorrect email or password"
                    UI-->>U: Display generic error
                else Password matches
                    API->>JWT: Generate access token (user_id, role, store_id) and refresh token
                    JWT-->>API: Return tokens
                    API-->>UI: 200 OK {accessToken, refreshToken, role}
                    UI-->>U: Redirect based on role (Dashboard / POS / Store Mgmt / Admin)
                end
            end
        end
    end
```

---

## UC 2: Register

```mermaid
sequenceDiagram
    actor C as Customer
    participant UI as Register Page
    participant API as Auth API
    participant Email as Email Service
    participant DB as Database
    participant JWT as JWT Service

    C->>UI: Click "Register"
    UI-->>C: Display registration form
    C->>UI: Fill info and submit
    UI->>API: POST /auth/register {name, email, password}
    API->>DB: Check if email exists
    alt Email already registered
        DB-->>API: Email found
        API-->>UI: 409 "Account exists"
        UI-->>C: Suggest logging in instead
    else Email available
        API->>API: Validate input format
        alt Invalid input
            API-->>UI: 400 Validation errors
            UI-->>C: Highlight fields with errors
        else Valid input
            API->>DB: Store OTP record (name, password_hash, otp_hash, expires_at)
            API->>Email: Send OTP to customer email
            Email-->>C: OTP email delivered
            API-->>UI: OTP sent, show verification form
            C->>UI: Enter OTP
            UI->>API: POST /auth/verify-otp {email, otp}
            API->>DB: Validate OTP (hash match, not expired)
            alt OTP invalid or expired
                API-->>UI: 400 "Invalid or expired OTP"
                UI-->>C: Display error
            else OTP valid
                API->>DB: Create user_account (role: CUSTOMER, status: ACTIVE)
                API->>DB: Create member record with unique QR code, default tier (Silver)
                API->>DB: Create wallet (balance: 0)
                API->>JWT: Generate access token and refresh token
                JWT-->>API: Return tokens
                API-->>UI: 201 Created {tokens, user}
                UI-->>C: Success message, redirect to Dashboard
            end
        end
    end
```

---

## UC 3: Check Points Balance

```mermaid
sequenceDiagram
    actor C as Customer
    participant UI as Dashboard
    participant API as Wallet API
    participant DB as Database

    C->>UI: Click points balance widget
    UI->>API: GET /me/wallet (JWT: memberId)
    API->>DB: SELECT wallet WHERE member_id = ?
    DB-->>API: Wallet record (balance_cache)
    API->>DB: SELECT ledger summary (EARN, REDEEM, EXPIRE totals)
    DB-->>API: Points breakdown
    API-->>UI: 200 {availableBalance, totalEarned, totalRedeemed, totalExpired}
    UI-->>C: Display detailed points breakdown
```

---

## UC 4: View Membership Tier

```mermaid
sequenceDiagram
    actor C as Customer
    participant UI as Dashboard
    participant API as Tier API
    participant DB as Database

    C->>UI: Navigate to "Membership Tier"
    UI->>API: GET /me/tier (JWT: memberId)
    API->>DB: SELECT member current tier and tier_history
    DB-->>API: Current tier info
    API->>DB: SELECT membership_tier rules (all tiers, thresholds, benefits)
    DB-->>API: Tier rules and benefits
    API->>DB: SELECT accumulated spending in current evaluation period
    DB-->>API: Spending total
    API->>API: Calculate progress toward next tier
    alt Spending below maintenance threshold
        API->>API: Flag warning: risk of downgrade
        API-->>UI: 200 {tier, benefits, progress, downgradeWarning}
        UI-->>C: Display tier info and downgrade warning
    else On track
        API-->>UI: 200 {tier, benefits, progress, nextTierThreshold}
        UI-->>C: Display tier info and progress bar
    end
```

---

## UC 5: View Point Ledger

```mermaid
sequenceDiagram
    actor C as Customer
    participant UI as Dashboard
    participant API as Ledger API
    participant DB as Database

    C->>UI: Navigate to "View History"
    UI->>API: GET /me/ledger?page=1&size=20 (JWT: memberId)
    API->>DB: SELECT ledger WHERE wallet.member_id = ? ORDER BY created_at DESC
    DB-->>API: Ledger records (EARN, REDEEM, EXPIRE)
    API-->>UI: 200 {records[], pagination}
    UI-->>C: Display chronological point transactions
    opt Apply filters
        C->>UI: Select filter (type, date range)
        UI->>API: GET /me/ledger?type=EARN&from=...&to=...
        API->>DB: Filtered query
        DB-->>API: Filtered records
        API-->>UI: 200 {filteredRecords[], pagination}
        UI-->>C: Display filtered results
    end
```

---

## UC 6: Redeem Points for Vouchers

```mermaid
sequenceDiagram
    actor C as Customer
    participant UI as Rewards Catalog
    participant API as Redemption API
    participant DB as Database

    C->>UI: Browse rewards catalog
    UI->>API: GET /rewards?status=ACTIVE
    API->>DB: SELECT rewards WHERE status = ACTIVE
    DB-->>API: Reward list
    API-->>UI: 200 {data[], pagination}
    UI-->>C: Display rewards (name, points cost, stock)

    C->>UI: Select reward, click "Redeem"
    UI-->>C: Confirmation dialog (reward details, cost, balance)

    alt Insufficient points (client-side pre-check)
        UI-->>C: Error "Not enough points"
    else Customer cancels
        C->>UI: Close dialog
        UI-->>C: No changes
    else Customer confirms
        C->>UI: Click "Confirm"
        UI->>UI: Disable button, generate Idempotency-Key (UUID v4) for this attempt
        UI->>API: POST /rewards/{id}/redeem, header Idempotency-Key (JWT: memberId)

        alt Header missing
            API-->>UI: 400 IDEMPOTENCY_KEY_REQUIRED
            UI-->>C: Error message
        else Header present
            API->>DB: BEGIN TRANSACTION
            API->>DB: SELECT wallet WHERE member_id = ? FOR UPDATE (lock)

            opt Concurrent request from the same member
                Note over DB: Second request waits for the wallet lock
            end

            API->>DB: SELECT idempotency_key WHERE id_key = ? AND member_id = ? AND not expired
            alt Key found (replay of a completed redemption)
                DB-->>API: Stored response_snapshot
                API->>DB: ROLLBACK (release lock, nothing written)
                API-->>UI: 200 same body as the original 201
                UI-->>C: Show the same voucher, points not deducted again
            else Key not found (first attempt)
                API->>DB: SELECT reward WHERE id = ? AND status = ACTIVE
                alt Reward missing or inactive
                    API->>DB: ROLLBACK
                    API-->>UI: 404 REWARD_NOT_FOUND
                    UI-->>C: Error, refresh catalog
                else Reward active
                    API->>API: Re-validate balance >= pointsRequired (inside the lock)
                    alt Insufficient points
                        API->>DB: ROLLBACK
                        API-->>UI: 409 INSUFFICIENT_POINTS
                        UI-->>C: Error message
                    else Balance OK
                        API->>API: Check reward stock > 0 (inside the lock)
                        alt Stock depleted
                            API->>DB: ROLLBACK
                            API-->>UI: 409 OUT_OF_STOCK
                            UI-->>C: Error, refresh catalog
                        else Stock available
                            API->>DB: UPDATE wallet: deduct points (balance_cache)
                            API->>DB: UPDATE reward: stock -= 1
                            API->>DB: INSERT voucher (random unique code, status ACTIVE, expiry = now + validityDays, snapshots of discount type, value and min amount)
                            API->>DB: INSERT ledger (type REDEEM, points_delta -N, voucher_id)
                            API->>DB: INSERT ledger_allocation (earliest-expiring EARN lots first)
                            API->>DB: INSERT idempotency_key (id_key, member_id, response_snapshot, expires_at = now + 24h)
                            API->>DB: COMMIT
                            API-->>UI: 201 {voucherId, voucherCode, expiryDate, pointsSpent}
                            UI-->>C: Success: voucher code and expiry date
                        end
                    end
                end
            end
        end

        opt Response lost (timeout or network drop)
            UI->>API: Retry POST /rewards/{id}/redeem with the SAME Idempotency-Key
            Note over API,DB: Wallet lock, then key lookup finds the stored response, no second deduction
            API-->>UI: 200 {voucherId, voucherCode, expiryDate, pointsSpent}
            UI-->>C: Show the voucher
        end

        Note over UI,API: Failed attempts are rolled back and store no key. A new redemption needs a new key
    end
```

---

## UC 7: Scan QR Code

```mermaid
sequenceDiagram
    actor Ca as Cashier
    actor Cu as Customer
    participant UI as POS Screen
    participant QR as QR Decoder (Client)
    participant API as Member API
    participant DB as Database

    Ca->>UI: Open "Create Invoice", click "Scan QR"
    UI->>QR: Activate camera

    alt Camera unavailable
        QR-->>UI: Camera access error
        UI-->>Ca: "Camera unavailable", open manual entry
        Ca->>UI: Type member identifier manually
    else Camera available
        Cu->>QR: Present QR code
        QR->>QR: Decode QR string
        QR-->>UI: Decoded identifier
    end

    UI->>API: POST /members/identify {identifier}
    API->>DB: SELECT member WHERE qr_code = ?
    alt Member not found
        DB-->>API: No record
        API-->>UI: 404 "Member not found"
        UI-->>Ca: "Member not found, please check the code"
    else Member found
        DB-->>API: Member record
        API->>API: Check member status
        alt Account LOCKED
            API-->>UI: 403 "Account is locked"
            UI-->>Ca: "Member's account is locked"
        else Email not verified
            API-->>UI: 403 "Account not verified"
            UI-->>Ca: "Account not verified"
        else Account ACTIVE and verified
            API->>DB: SELECT tier, wallet balance
            DB-->>API: Tier and points info
            API-->>UI: 200 {name, tier, availablePoints}
            UI->>UI: Stop camera feed
            UI-->>Ca: Display customer info on invoice screen
        end
    end
```

---

## UC 8: Apply Voucher

```mermaid
sequenceDiagram
    actor Ca as Cashier
    participant UI as POS Screen
    participant API as Invoice API
    participant DB as Database

    Ca->>UI: Click "Apply Voucher", enter voucher code
    UI->>API: POST /invoices/{id}/voucher {voucherCode}
    Note over API: Rate limited per IP and account (429 TOO_MANY_REQUESTS)

    API->>DB: SELECT invoice WHERE id = ?
    alt Invoice does not exist
        API-->>UI: 404 NOT_FOUND
        UI-->>Ca: Error message
    else Invoice belongs to another store or cashier
        API->>DB: INSERT audit_log (SECURITY_VIOLATION)
        API-->>UI: 403 FORBIDDEN
        UI-->>Ca: Access denied
    else Invoice is not DRAFT
        API-->>UI: 409 INVOICE_NOT_DRAFT
        UI-->>Ca: Voucher cannot be changed on this invoice
    else Own DRAFT invoice
        API->>DB: SELECT voucher WHERE code = ?
        alt Voucher not found
            API-->>UI: 404 VOUCHER_NOT_FOUND
            UI-->>Ca: Error, no discount applied
        else Voucher found
            API->>API: Check voucher.member_id = invoice.member_id
            alt Owner mismatch
                API->>DB: INSERT audit_log (SECURITY_VIOLATION)
                API-->>UI: 403 VOUCHER_OWNER_MISMATCH
                UI-->>Ca: Voucher belongs to another customer
            else Owner matches
                API->>DB: SELECT voucher currently applied to this invoice
                alt Same voucher already applied
                    API-->>UI: 200 current {discountAmount, newTotal, lockExpiresAt} (idempotent)
                    UI-->>Ca: Display current totals
                else Another voucher applied and replace is not true
                    API-->>UI: 409 VOUCHER_ALREADY_APPLIED {details.currentVoucherCode}
                    UI-->>Ca: Ask "Replace current voucher with the new one?"
                    Note over UI,API: If confirmed, UI re-sends the same request with replace = true
                else The first voucher applied, or another voucher applied and replace = true
                    API->>API: Check grossTotal >= minInvoiceAmount
                    alt Below minimum
                        API-->>UI: 400 BELOW_MIN_AMOUNT {details.shortfall}
                        UI-->>Ca: Display the amount still missing (current voucher unchanged)
                    else Minimum met
                        API->>API: Calculate discount (FIXED = discountValue, PERCENT = floor(grossTotal x value / 100), never above grossTotal)
                        API->>DB: BEGIN TRANSACTION
                        API->>DB: Atomic UPDATE new voucher SET status = PENDING_USE, invoice_id, locked_at = now, lock_expires_at = now + ttl WHERE id, member_id, not expired, and status ACTIVE or stale PENDING_USE (lock_expires_at passed)
                        DB-->>API: Rows updated
                        alt 0 rows updated (lost the race or not usable)
                            API->>DB: ROLLBACK (old voucher stays applied and locked)
                            API->>DB: SELECT new voucher to determine the reason
                            API-->>UI: 400 VOUCHER_UNAVAILABLE {details.reason: USED, EXPIRED, CANCELLED or IN_USE_ON_ANOTHER_INVOICE}
                            UI-->>Ca: Display the reason, current voucher unchanged
                        else 1 row updated (new lock acquired)
                            opt Replacing an existing voucher
                                API->>DB: UPDATE old voucher SET status = ACTIVE, clear invoice_id, locked_at, lock_expires_at WHERE id = oldId AND invoice_id = this invoice
                                API->>DB: INSERT audit_log (action VOUCHER_REPLACED, old voucher, new voucher)
                            end
                            API->>DB: COMMIT
                            API-->>UI: 200 {discountAmount, newTotal, lockExpiresAt, replacedVoucherCode?}
                            UI-->>Ca: Display updated total with the new voucher line
                        end
                    end
                end
            end
        end
    end

    opt Cashier removes voucher before payment
        Ca->>UI: Click "Remove voucher"
        UI->>API: DELETE /invoices/{id}/voucher
        API->>API: Verify invoice belongs to this store and cashier, status DRAFT
        alt No voucher applied
            API-->>UI: 404 NO_VOUCHER_APPLIED
            UI-->>Ca: Nothing to remove
        else Voucher applied
            API->>DB: UPDATE voucher SET status = ACTIVE, clear invoice_id, locked_at, lock_expires_at
            API-->>UI: 200 {message: "Voucher released", discountAmount: 0, newTotal}
            UI-->>Ca: Revert to the original total
        end
    end

    opt Cashier changes or removes a line
        Ca->>UI: Change quantity or remove a line
        UI->>API: PATCH /invoices/{id}/items/{itemId} {quantity} or DELETE /invoices/{id}/items/{itemId}
        API->>DB: Update or delete the line, recalculate grossTotal
        alt Voucher applied and grossTotal now below minInvoiceAmount
            API->>DB: UPDATE voucher SET status = ACTIVE, clear invoice_id and lock fields
            API-->>UI: 200 full invoice {voucherRemoved: true, notice}
            UI-->>Ca: Notice: voucher removed, subtotal below minimum
        else Voucher still valid or none applied
            API->>API: Recalculate discount from the new grossTotal
            API-->>UI: 200 full invoice {voucherRemoved: false}
            UI-->>Ca: Display updated totals
        end
    end

    Note over API,DB: If the lock expires before payment, a scheduled sweep or the next apply attempt releases it. Confirming payment then fails with 409 VOUCHER_NO_LONGER_VALID (UC 9)
```

---

## UC 9: Create Sales Invoice

```mermaid
sequenceDiagram
    actor Ca as Cashier
    participant UI as POS Screen
    participant API as Invoice API
    participant RE as Rule Engine
    participant DB as Database

    Ca->>UI: Open "Create Invoice"
    UI-->>Ca: Screen disabled until customer identified

    Note over Ca,UI: Invoke UC 7 - Scan QR Code
    Ca->>UI: Scan or enter customer QR
    UI->>API: POST /members/identify {identifier}
    API-->>UI: 200 {memberId, name, tier, availablePoints}
    UI-->>Ca: Display customer info

    UI->>API: POST /invoices {memberId}
    API->>DB: Re-check member status (may have changed since identify)
    alt Member not found
        API-->>UI: 404 MEMBER_NOT_FOUND
        UI-->>Ca: Error, identify the customer again
    else Member locked or not verified
        API-->>UI: 403 ACCOUNT_LOCKED or ACCOUNT_NOT_VERIFIED
        UI-->>Ca: Error, no invoice created
    else Member OK
        API->>DB: INSERT invoice (status DRAFT, member_id, store_id and cashier_id from JWT)
        API-->>UI: 201 {id, status: DRAFT, items: [], grossTotal: 0, total: 0}
        UI-->>Ca: Invoice screen enabled
    end
    Note over Ca,DB: Steps below apply only after the DRAFT invoice exists

    loop Add products
        Ca->>UI: Search product by name or code
        UI->>API: GET /products?search=...&status=ACTIVE
        API->>DB: SELECT product WHERE name or code contains ? AND status = ACTIVE
        DB-->>API: Product page
        API-->>UI: 200 {data[], pagination}
        alt No product found
            UI-->>Ca: "Product unavailable", allow search again
        else Product found
            Ca->>UI: Choose product and quantity
            UI->>API: POST /invoices/{id}/items {productId, quantity}
            alt Invoice belongs to another store or cashier
                API->>DB: INSERT audit_log (SECURITY_VIOLATION)
                API-->>UI: 403 FORBIDDEN
                UI-->>Ca: Access denied
            else Invoice is not DRAFT
                API-->>UI: 409 INVOICE_NOT_DRAFT
                UI-->>Ca: Invoice can no longer be edited
            else Quantity below 1
                API-->>UI: 400 INVALID_QUANTITY
                UI-->>Ca: Highlight quantity field
            else Product missing or inactive
                API-->>UI: 404 PRODUCT_UNAVAILABLE
                UI-->>Ca: "Product unavailable"
            else Line accepted
                API->>DB: INSERT invoice_item (snapshot productName, unitPrice, categoryId) or increase quantity of the existing line for the same product
                API->>API: Recalculate grossTotal, discount and total
                API-->>UI: 201 full invoice {items[], grossTotal, discountAmount, total}
                UI-->>Ca: Display lines, subtotal and total
            end
        end
    end

    opt Change quantity or remove a line
        Ca->>UI: Edit quantity or remove a line
        UI->>API: PATCH /invoices/{id}/items/{itemId} {quantity} or DELETE /invoices/{id}/items/{itemId}
        API->>DB: Update or delete the line, recalculate totals
        API-->>UI: 200 full invoice (voucherRemoved: true if UC 8 auto-release applies)
        UI-->>Ca: Display updated lines and totals
    end

    opt Apply voucher
        Ca->>UI: Enter voucher code
        Note over Ca,DB: Invoke UC 8 - Apply Voucher (POST /invoices/{id}/voucher)
    end

    alt Cashier cancels the draft
        Ca->>UI: Click "Cancel invoice"
        UI->>API: POST /invoices/{id}/cancel
        API->>DB: UPDATE invoice SET status = CANCELLED (only if DRAFT, own store and cashier)
        opt Voucher applied
            API->>DB: UPDATE voucher SET status = ACTIVE, clear invoice_id and lock fields
        end
        API-->>UI: 200 {id, status: CANCELLED}
        UI-->>Ca: Invoice cancelled, no points credited
        Note over API,DB: A scheduled job also cancels drafts older than invoice.draftTtlMinutes and releases their vouchers
    else Cashier clicks "Confirm Payment"
        UI->>API: POST /invoices/{id}/confirm (no body, data comes from the stored draft)
        API->>DB: BEGIN TRANSACTION
        API->>DB: UPDATE invoice SET status = PAID, paid_at = now, invoice_no WHERE id AND status = DRAFT AND store_id AND cashier_id
        alt 0 rows updated
            API->>DB: SELECT invoice WHERE id = ?
            alt Invoice does not exist
                API->>DB: ROLLBACK
                API-->>UI: 404 NOT_FOUND
                UI-->>Ca: Error message
            else Belongs to another store or cashier
                API->>DB: ROLLBACK
                API->>DB: INSERT audit_log (SECURITY_VIOLATION)
                API-->>UI: 403 FORBIDDEN
                UI-->>Ca: Access denied
            else Already PAID (double click or retry)
                API->>DB: ROLLBACK
                API-->>UI: 200 stored result unchanged, nothing credited again
                UI-->>Ca: Show the original confirmation
            else CANCELLED
                API->>DB: ROLLBACK
                API-->>UI: 409 INVOICE_CANCELLED
                UI-->>Ca: Invoice was cancelled
            end
        else 1 row updated (this request owns the DRAFT to PAID transition)
            API->>DB: SELECT invoice_items, recalculate grossTotal from stored lines
            alt Draft has no lines
                API->>DB: ROLLBACK (invoice stays DRAFT)
                API-->>UI: 400 EMPTY_ITEMS
                UI-->>Ca: Add at least one product
            else Draft has lines
                API->>DB: SELECT voucher locked to this invoice (if any)
                alt Voucher lock expired or voucher no longer held by this invoice
                    API->>DB: ROLLBACK (invoice stays DRAFT)
                    API-->>UI: 409 VOUCHER_NO_LONGER_VALID
                    UI-->>Ca: Re-apply or remove the voucher, then confirm again
                else No voucher, or voucher still PENDING_USE with an unexpired lock
                    opt Voucher applied
                        API->>DB: UPDATE voucher SET status = USED, used_at = now
                    end
                    API->>DB: UPDATE invoice SET discount_amount, total = grossTotal - discount

                    Note over API,RE: Points are calculated on grossTotal, before any voucher (BR-02)
                    API->>RE: Calculate points (grossTotal, line categories, member tier)
                    RE->>DB: SELECT earning_rules WHERE status = ACTIVE AND valid today AND time window contains paid_at (business timezone)
                    DB-->>RE: Active rules
                    RE->>RE: Per rule: matchedAmount (lines in the rule category, or whole grossTotal), rawPoints = matchedAmount / amountPerPoint (decimal, no rounding)
                    RE->>RE: points = floor(sum of rawPoints x tier.pointMultiplier), floor applied once at the end
                    RE-->>API: pointsEarned, rule hits, multiplier
                    API->>DB: UPDATE invoice SET multiplier_snapshot
                    API->>DB: INSERT invoice_rule_hit (matched_amount, raw_points) per matched rule

                    alt points = 0
                        Note over API: No EARN ledger row is written
                    else points > 0
                        API->>DB: UPDATE wallet: add points (balance_cache)
                        API->>DB: INSERT ledger (type EARN, points_delta, invoice_id UNIQUE, expires_at = paid_at + points.expiryMonths)
                    end

                    API->>DB: SELECT SUM(total) of PAID invoices in the evaluation period
                    DB-->>API: Spending total
                    API->>API: Compare spending with tier thresholds
                    opt Reaches a higher tier threshold
                        API->>DB: UPDATE member tier
                        API->>DB: INSERT tier_history
                    end

                    API->>DB: COMMIT
                    API-->>UI: 200 {invoiceNo, grossTotal, discountAmount, totalPaid, pointsEarned, newTier}
                    UI-->>Ca: Confirmation: total paid and points earned
                end
            end
        end
    end
```

---

## UC 10: Manage Cashier Accounts

```mermaid
sequenceDiagram
    actor SM as Store Manager
    participant UI as Store Mgmt Dashboard
    participant API as Account API
    participant DB as Database
    participant Email as Email Service

    SM->>UI: Open "Cashier Accounts"
    UI->>API: GET /cashiers (JWT: store_id)
    API->>DB: SELECT users WHERE role = CASHIER AND store_id = manager's store_id
    DB-->>API: Cashier list
    API-->>UI: 200 {cashiers[]}
    UI-->>SM: Display cashier list (own store only)

    alt Add new cashier
        SM->>UI: Click "Add new cashier"
        SM->>UI: Enter name, email, temp password
        UI->>API: POST /cashiers {name, email, password}
        API->>DB: Check email uniqueness
        alt Duplicate email
            API-->>UI: 409 "Email already in use"
            UI-->>SM: Display error
        else Email unique
            API->>API: Validate input (format, password strength)
            alt Invalid input
                API-->>UI: 400 Validation errors
                UI-->>SM: Highlight invalid fields
            else Valid
                API->>DB: INSERT user_account (role: CASHIER, status: ACTIVE, store_id from JWT)
                API->>Email: Send credentials to cashier email
                API-->>UI: 201 Created
                UI-->>SM: Success, update list
            end
        end

    else Lock or unlock cashier
        SM->>UI: Toggle lock on cashier
        UI->>API: PATCH /cashiers/{id}/status {status: LOCKED or ACTIVE}
        API->>DB: SELECT user_account WHERE id AND role = CASHIER
        API->>API: Verify cashier belongs to manager's store_id (from JWT)
        alt Not found or different store
            API-->>UI: 403 Forbidden
            API->>DB: INSERT audit_log (security violation)
            UI-->>SM: Access denied
        else Authorized
            API->>DB: BEGIN TRANSACTION
            API->>DB: UPDATE user_account SET status
            opt Locking
                API->>DB: UPDATE refresh_token SET revoked_at = NOW() WHERE user_id
            end
            API->>DB: INSERT audit_log (old_value, new_value, actor_id)
            API->>DB: COMMIT
            Note over API: Auth filter checks account status on every request, so a locked cashier's current access token stops working immediately
            API-->>UI: 200 {id, status}
            UI-->>SM: Status updated
        end

    else Delete cashier
        SM->>UI: Attempt delete
        UI->>API: DELETE /cashiers/{id}
        API->>DB: Check cashier belongs to manager's store and has invoice history
        alt Has transaction history
            API-->>UI: 409 "Cannot delete, has transaction history"
            UI-->>SM: Suggest locking account instead
        else No history
            API->>DB: DELETE user_account
            API->>DB: INSERT audit_log (old_value, actor_id)
            API-->>UI: 204 No Content
            UI-->>SM: Cashier removed, update list
        end
    end
```

---

## UC 11: Manage Products and Categories

```mermaid
sequenceDiagram
    actor A as Admin
    participant UI as Product Mgmt Page
    participant API as Product API
    participant DB as Database

    A->>UI: Open "Product Management"
    UI->>API: GET /categories and GET /products
    API->>DB: SELECT categories
    API->>DB: SELECT products with filters
    DB-->>API: Categories and products
    API-->>UI: 200 {categories[], products[]}
    UI-->>A: Display categories and products with search and filter

    alt Add category
        A->>UI: Click "Add Category", enter name
        UI->>API: POST /categories {name}
        API->>DB: Check duplicate category name
        alt Duplicate
            API-->>UI: 409 "Category already exists"
            UI-->>A: Display error
        else Unique
            API->>DB: INSERT product_category
            API-->>UI: 201 Created
            UI-->>A: Category added
        end

    else Add product
        A->>UI: Click "Add Product", fill code, name, price, category
        UI->>API: POST /products {code, name, price, category_id}
        API->>API: Validate (code unique, price > 0, category exists)
        alt Invalid input
            API-->>UI: 400 Validation errors
            UI-->>A: Highlight invalid fields
        else Valid
            API->>DB: INSERT product (status: ACTIVE)
            API-->>UI: 201 Created
            UI-->>A: Product added
        end

    else Edit product or category
        A->>UI: Modify fields, save
        UI->>API: PUT /products/{id} or PUT /categories/{id}
        API->>API: Validate updates
        API->>DB: UPDATE record
        API-->>UI: 200 Updated
        UI-->>A: Changes saved

    else Activate or deactivate product
        A->>UI: Change product status
        UI->>API: PATCH /products/{id}/status {status: ACTIVE or INACTIVE}
        API->>DB: UPDATE product SET status
        API->>DB: INSERT audit_log (old_value, new_value, actor_id)
        API-->>UI: 200 {id, status}
        UI-->>A: Product hidden from new invoices, historical records intact

    else Deactivate category (may be referenced by Rule Engine)
        A->>UI: Deactivate category
        UI->>API: PATCH /categories/{id}/status {status: INACTIVE}
        API->>DB: Check earning_rule references
        alt Referenced by active rule and not confirmed
            API-->>UI: 409 Warning "Category used by active earning rules"
            UI-->>A: Require confirmation
            alt Admin cancels
                A->>UI: Cancel
                UI-->>A: No changes made
            else Admin confirms
                A->>UI: Confirm
                UI->>API: PATCH /categories/{id}/status {status: INACTIVE, confirm: true}
                API->>DB: UPDATE product_category SET status
                API->>DB: INSERT audit_log (old_value, new_value, actor_id)
                API-->>UI: 200 Deactivated with warning
                UI-->>A: Category deactivated
            end
        else Not referenced
            API->>DB: UPDATE product_category SET status
            API->>DB: INSERT audit_log (old_value, new_value, actor_id)
            API-->>UI: 200 {id, status}
            UI-->>A: Category deactivated
        end
    end
```

---

## UC 12: Configure Rule Engine

```mermaid
sequenceDiagram
    actor A as Admin
    participant UI as Rule Engine Page
    participant API as Rule API
    participant DB as Database

    A->>UI: Navigate to "Rule Engine Configuration"
    UI->>API: GET /earning-rules
    API->>DB: SELECT earning_rules with conditions
    DB-->>API: Rules list
    API-->>UI: 200 {rules[]}
    UI-->>A: Display existing earning rules

    alt Create new rule
        A->>UI: Click "Create New Rule"
        UI-->>A: Form: name, ratio, category, time window, dates, status
        A->>UI: Fill form and submit
        UI->>API: POST /earning-rules {name, amountPerPoint, category_id, timeFrom, timeTo, validFrom, validTo}
        API->>API: Validate (ratio > 0, valid date range)
        API->>DB: Check overlapping active rule with identical conditions
        alt Conflict detected
            API-->>UI: 409 "Overlapping rule conflict"
            UI-->>A: Show conflict error
        else No conflict
            API->>DB: INSERT earning_rule (status: ACTIVE)
            API-->>UI: 201 Created
            UI-->>A: Success, return to list
        end

    else Edit existing rule
        A->>UI: Select rule, edit
        UI->>API: PUT /earning-rules/{id} {updated fields}
        API->>API: Validate rule
        API->>DB: UPDATE earning_rule
        API-->>UI: 200 Updated
        UI-->>A: Rule updated

    else Toggle rule status
        A->>UI: Toggle ACTIVE/INACTIVE from list
        UI->>API: PATCH /earning-rules/{id}/status {status}
        API->>DB: UPDATE earning_rule SET status
        API-->>UI: 200 Status toggled
        UI-->>A: Status updated immediately
    end
```

---

## UC 13: Manage Store Manager Accounts

```mermaid
sequenceDiagram
    actor A as Admin
    participant UI as Admin Dashboard
    participant API as Account API
    participant DB as Database
    participant Email as Email Service

    A->>UI: Navigate to "Store Manager Accounts"
    UI->>API: GET /store-managers
    API->>DB: SELECT users WHERE role = STORE_MANAGER (with store info)
    DB-->>API: Store managers list
    API-->>UI: 200 {managers[]}
    UI-->>A: Display list (name, email, store, status)

    alt Add new Store Manager
        A->>UI: Click "Add New Store Manager"
        A->>UI: Enter name, email, temp password
        UI->>API: GET /stores?hasManager=false
        API-->>UI: Unassigned stores list
        UI-->>A: (Optional) Select store from dropdown
        A->>UI: Submit
        UI->>API: POST /store-managers {name, email, password, store_id?}
        API->>DB: Check email uniqueness
        alt Duplicate email
            API-->>UI: 409 "Email already in use"
            UI-->>A: Display error
        else Email unique
            API->>API: Validate input
            alt Invalid
                API-->>UI: 400 Validation errors
                UI-->>A: Highlight invalid fields
            else Valid
                opt Store selected
                    API->>DB: Check store has no active manager
                end
                alt Store already assigned
                    API-->>UI: 409 "Store already has a manager"
                    UI-->>A: Display race condition error, no changes made
                else Store free or none selected
                    API->>DB: INSERT user_account (role: STORE_MANAGER, store_id)
                    API->>Email: Send credentials
                    API-->>UI: 201 Created
                    UI-->>A: Success, update list
                end
            end
        end

    else Lock or unlock account
        A->>UI: Toggle lock
        UI->>API: PATCH /store-managers/{id}/status {status: LOCKED or ACTIVE}
        API->>DB: SELECT user_account WHERE id AND role = STORE_MANAGER
        alt Not found
            API-->>UI: 404 "Store manager not found"
            UI-->>A: Display error
        else Found
            API->>DB: BEGIN TRANSACTION
            API->>DB: UPDATE user_account SET status
            opt Locking
                API->>DB: UPDATE refresh_token SET revoked_at = NOW() WHERE user_id
            end
            API->>DB: INSERT audit_log (old_value, new_value, actor_id)
            API->>DB: COMMIT
            Note over API: Store assignment remains and cashiers continue normally. Auth filter rejects the locked manager on every request
            API-->>UI: 200 {id, status}
            UI-->>A: Status updated
        end

    else Remove manager from store
        A->>UI: Clear store assignment
        UI->>API: PATCH /store-managers/{id} {store_id: null}
        API->>DB: UPDATE user_account SET store_id = NULL
        API->>DB: INSERT audit_log (old_value, new_value, actor_id)
        API-->>UI: 200 Updated
        UI-->>A: Manager now unassigned
    end
```

---

## UC 14: Manage Stores

```mermaid
sequenceDiagram
    actor A as Admin
    participant UI as Admin Dashboard
    participant API as Store API
    participant DB as Database

    A->>UI: Open "Stores" management
    UI->>API: GET /stores
    API->>DB: SELECT stores with manager info
    DB-->>API: Store list
    API-->>UI: 200 {stores[]}
    UI-->>A: Display stores (name, address, manager, status)

    alt Add new store
        A->>UI: Click "Add New Store"
        A->>UI: Enter name, address, phone
        UI->>API: GET /store-managers?unassigned=true
        API-->>UI: Available managers
        A->>UI: (Optional) Select manager, then submit
        UI->>API: POST /stores {name, address, phone, manager_id?}
        API->>API: Validate (non-empty, unique name)
        alt Invalid or duplicate name
            API-->>UI: 400/409 Error
            UI-->>A: Display validation error
        else Valid
            API->>DB: INSERT store (status: ACTIVE)
            opt Manager selected
                API->>DB: UPDATE manager SET store_id = new_store_id
            end
            API-->>UI: 201 Created
            UI-->>A: Success, update list
        end

    else Edit store
        A->>UI: Modify name, address, phone, then save
        UI->>API: PUT /stores/{id}
        API->>DB: UPDATE store
        API-->>UI: 200 Updated
        UI-->>A: Store updated

    else Deactivate store
        A->>UI: Deactivate store
        UI->>API: PATCH /stores/{id}/status {status: INACTIVE}
        API->>DB: Check active manager and cashiers count
        alt Has active staff
            API-->>UI: Warning "Store has active manager and N cashier(s)"
            UI-->>A: Confirm dialog
            alt Admin cancels
                A->>UI: Cancel
                UI-->>A: No changes made
            else Admin confirms
                A->>UI: Confirm
                UI->>API: PATCH /stores/{id}/status {status: INACTIVE, confirm: true}
                API->>DB: UPDATE store SET status = INACTIVE
                Note over DB: Staff cannot log in, historical data intact
                API-->>UI: 200 Deactivated
                UI-->>A: Store deactivated
            end
        else No active staff
            API->>DB: UPDATE store SET status = INACTIVE
            API-->>UI: 200 Deactivated
            UI-->>A: Store deactivated
        end
    end
```

---

## UC 15: Manage Reward Inventory and Vouchers

```mermaid
sequenceDiagram
    actor A as Admin
    participant UI as Reward Mgmt Page
    participant API as Reward API
    participant DB as Database

    A->>UI: Navigate to "Reward and Voucher Management"
    UI->>API: GET /rewards
    API->>DB: SELECT rewards (name, type, points, stock, status)
    DB-->>API: Rewards list
    API-->>UI: 200 {rewards[]}
    UI-->>A: Display rewards list

    alt Add new reward
        A->>UI: Click "Add New Reward"
        A->>UI: Fill name, type, discount, minInvoice, points, stock, validity
        UI->>API: POST /rewards {fields}
        API->>API: Validate (positive numbers, valid discount type)
        API->>DB: Check duplicate reward name
        alt Duplicate name
            API-->>UI: 409 "Reward name already exists"
            UI-->>A: Display error
        else Unique
            API->>DB: INSERT reward (status: ACTIVE)
            API-->>UI: 201 Created
            UI-->>A: Success, appears in customer catalog
        end

    else Edit reward
        A->>UI: Modify fields, save
        UI->>API: PUT /rewards/{id}
        API->>DB: UPDATE reward (future redemptions only)
        Note over DB: Existing issued vouchers keep original terms
        API-->>UI: 200 Updated
        UI-->>A: Reward updated

    else Adjust stock
        A->>UI: Enter delta (+/-) with reason
        UI->>API: PATCH /rewards/{id}/stock {delta, reason}
        API->>DB: UPDATE reward stock (optimistic lock: version check)
        alt Version mismatch (concurrent edit)
            API-->>UI: 409 "Conflict, please reload"
            UI-->>A: Prompt reload
        else Success
            API->>DB: INSERT audit_log (old_value, new_value, actor_id)
            API-->>UI: 200 Stock updated
            UI-->>A: Stock updated
        end

    else Activate or deactivate reward
        A->>UI: Toggle status
        UI->>API: PATCH /rewards/{id}/status {status: ACTIVE or INACTIVE}
        API->>DB: UPDATE reward SET status
        API->>DB: INSERT audit_log (old_value, new_value, actor_id)
        Note over DB: Inactive hidden from catalog, existing vouchers remain valid
        API-->>UI: 200 {id, status}
        UI-->>A: Status updated

    else Cancel issued voucher
        A->>UI: Open "Issued Vouchers" tab
        UI->>API: GET /vouchers?rewardId={id}
        API-->>UI: Voucher list
        A->>UI: Select voucher, cancel with reason
        UI->>API: PATCH /vouchers/{id}/cancel {reason}
        API->>DB: UPDATE voucher SET status = CANCELLED, cancelled_by
        API->>DB: INSERT audit_log (old_value, new_value, reason, actor_id)
        API-->>UI: 200 Cancelled
        UI-->>A: Voucher cancelled

    else Delete reward
        A->>UI: Attempt delete
        UI->>API: DELETE /rewards/{id}
        API->>DB: Check redemption history
        alt Has history
            API-->>UI: 409 "Cannot delete, has redemption history"
            UI-->>A: Suggest deactivating instead
        else No history
            API->>DB: DELETE reward
            API->>DB: INSERT audit_log (old_value, actor_id)
            API-->>UI: 204 No Content
            UI-->>A: Reward removed
        end
    end
```

---

## UC 16: Configure Membership Tiers

```mermaid
sequenceDiagram
    actor A as Admin
    participant UI as Tier Config Page
    participant API as Tier API
    participant DB as Database

    A->>UI: Navigate to "Membership Tiers"
    UI->>API: GET /membership-tiers
    API->>DB: SELECT membership_tiers ORDER BY rank_order
    DB-->>API: Tier list
    API-->>UI: 200 {tiers[]}
    UI-->>A: Display tiers (threshold, multiplier, benefits)

    alt Edit tier
        A->>UI: Click "Edit" on a tier
        A->>UI: Modify threshold, multiplier, benefits
        A->>UI: Click "Save"
        UI->>API: PUT /membership-tiers/{id} {threshold, pointMultiplier, benefits, version}
        API->>API: Validate tier structure
        Note over API: Silver threshold = 0, thresholds strictly increasing, multipliers > 0 and non-decreasing
        alt Invalid threshold order or multiplier
            API-->>UI: 400 Validation error
            UI-->>A: Display specific error
        else Valid
            API->>DB: Count members affected by new thresholds
            DB-->>API: Impact count
            alt Members affected and confirm is not true
                API-->>UI: 409 CONFIRMATION_REQUIRED {details: {affectedCount: 12}}
                UI-->>A: Display impact summary, ask confirmation
                alt Admin cancels
                    A->>UI: Cancel
                    UI-->>A: No changes saved
                else Admin confirms
                    A->>UI: Confirm
                    UI->>API: PUT /membership-tiers/{id} {threshold, pointMultiplier, benefits, version, confirm: true}
                    API->>DB: UPDATE membership_tier (optimistic lock: version)
                    alt Concurrent edit conflict
                        API-->>UI: 409 VERSION_CONFLICT
                        UI-->>A: Prompt reload
                    else Success
                        API->>DB: INSERT audit_log (old_value, new_value, admin_id, timestamp)
                        API-->>UI: 200 Updated tier
                        UI-->>A: Success message
                    end
                end
            else No members affected
                API->>DB: UPDATE membership_tier (optimistic lock: version)
                alt Concurrent edit conflict
                    API-->>UI: 409 VERSION_CONFLICT
                    UI-->>A: Prompt reload
                else Success
                    API->>DB: INSERT audit_log (old_value, new_value, admin_id, timestamp)
                    API-->>UI: 200 Updated tier
                    UI-->>A: Success message
                end
            end
        end

    else Add new tier
        A->>UI: Click "Add Tier" (e.g. Platinum)
        A->>UI: Enter name, threshold, multiplier, benefits
        UI->>API: POST /membership-tiers {fields}
        API->>API: Validate uniqueness and ordering
        API->>DB: INSERT membership_tier
        API->>DB: INSERT audit_log
        API-->>UI: 201 Created
        UI-->>A: New tier added

    else Delete tier
        A->>UI: Attempt delete
        UI->>API: DELETE /membership-tiers/{id}
        API->>DB: Check members in this tier and whether it is the base tier
        alt Base tier or has members
            API-->>UI: 409 "Cannot delete"
            UI-->>A: Suggest deactivation (base tier can never be deleted)
        end
    end
```

---

## UC 17: View Reports

```mermaid
sequenceDiagram
    actor U as Store Manager / Admin
    participant UI as Reports Page
    participant API as Report API
    participant DB as Database

    U->>UI: Navigate to "Reports"
    UI->>API: GET /reports/options (JWT: role, store_id)
    API->>API: Determine available report types by role
    Note over API: Admin: Revenue, Points, Tier (all stores).<br/>Store Manager: Revenue only (own store)
    API-->>UI: {reportTypes[], storeFilter?}
    UI-->>U: Display report panel with available options

    U->>UI: Select report type, date range, stores (Admin only)
    UI->>API: GET /reports/{type}?from=...&to=...&storeIds=...

    API->>API: Validate date range (start not after end, within max)
    alt Invalid date range
        API-->>UI: 400 "Invalid date range"
        UI-->>U: Highlight error
    else Valid
        API->>API: Enforce store scope (server-side)
        alt Store Manager attempts scope override
            API-->>UI: 403 Forbidden
            API->>DB: Log security violation
            UI-->>U: Access denied
        else Store Manager not assigned to store
            API-->>UI: 400 "No store assigned"
            UI-->>U: "Contact Admin"
        else Authorized scope
            alt Revenue Report
                API->>DB: SELECT SUM(invoice.total) GROUP BY day/month/quarter, store_id
            else Reward Points Report
                API->>DB: SELECT SUM(ledger.points_delta) BY type (EARN, REDEEM)
                API->>API: Calculate redemption rate
            else Membership Tier Report
                API->>DB: SELECT COUNT(member) GROUP BY tier
                API->>API: Calculate upgrade rate
            end
            DB-->>API: Report data

            alt No data
                API-->>UI: 200 {data: [], empty: true}
                UI-->>U: Empty-state message
            else Data available
                API-->>UI: 200 {summary, series[]}
                UI->>UI: Build charts from series (chart library)
                UI-->>U: Display charts and breakdowns
            end
        end
    end
```

---

## UC 18: View Vouchers

```mermaid
sequenceDiagram
    actor C as Customer
    participant UI as My Vouchers Page
    participant API as Voucher API
    participant DB as Database

    C->>UI: Open "My Vouchers"
    UI->>API: GET /me/vouchers (JWT: memberId)
    API->>API: Extract member_id from JWT (not client params)
    API->>DB: SELECT vouchers WHERE member_id = ? JOIN reward details ORDER BY issued_at DESC
    DB-->>API: Voucher list

    loop For each voucher
        API->>API: Compute effective status
        alt Stored ACTIVE but expiry_date < now
            API->>API: Render as EXPIRED
        else Stored PENDING_USE
            API->>API: Render as "In use at checkout"
        else Stored CANCELLED
            API->>API: Render as CANCELLED
        else Stored USED
            API->>API: Include invoice number and use date
        end
    end

    API-->>UI: 200 {vouchers[]}
    UI-->>C: Display list (name, discount, min amount, code, expiry, status)

    opt Click ACTIVE voucher
        C->>UI: Tap voucher card
        alt Voucher is PENDING_USE
            UI-->>C: "In use at checkout", code view disabled
        else Voucher is CANCELLED
            UI-->>C: "Cancelled", detail view disabled
        else Voucher is ACTIVE
            UI-->>C: Large code display
        end
    end
```

---

## UC 19: View Purchase History

```mermaid
sequenceDiagram
    actor C as Customer
    participant UI as Purchase History Page
    participant API as Invoice API
    participant DB as Database

    C->>UI: Open "Purchase History"
    UI->>API: GET /me/invoices?page=1&size=20 (JWT: memberId)
    API->>API: Extract member_id from JWT
    API->>DB: SELECT invoices WHERE member_id = ? AND status = PAID ORDER BY created_at DESC (paginated)
    DB-->>API: Invoice list
    API->>DB: SELECT ledger WHERE type = EARN AND invoice_id IN (...)
    DB-->>API: Points earned per invoice
    API-->>UI: 200 {invoices[], pagination}
    UI-->>C: Display list (invoice no, date, store, total, points earned)

    opt Filter by date range
        C->>UI: Set date range filter
        UI->>API: GET /me/invoices?from=...&to=...
        alt Invalid date range
            API-->>UI: 400 "Invalid date range"
            UI-->>C: Highlight date fields
        else Valid
            API->>DB: Filtered query
            API-->>UI: 200 Filtered results
            UI-->>C: Display filtered invoices
        end
    end

    opt View invoice details
        C->>UI: Click an invoice
        UI->>API: GET /me/invoices/{id}
        API->>API: Verify invoice.member_id = JWT member_id
        alt Ownership mismatch (URL injection)
            API-->>UI: 403 Forbidden
            API->>DB: Log security event to audit_log
            UI-->>C: Access denied
        else Authorized
            API->>DB: SELECT invoice_items JOIN product
            DB-->>API: Line items
            API->>DB: SELECT voucher discount (if any)
            DB-->>API: Voucher info
            API->>DB: SELECT ledger EARN record for invoice
            DB-->>API: Points earned
            API-->>UI: 200 {items[], subtotal, voucherDiscount?, total, pointsEarned}
            UI-->>C: Display full invoice details
        end
    end
```

---

## UC 20: Logout

```mermaid
sequenceDiagram
    actor U as User (Any Role)
    participant UI as Client Application
    participant API as Auth API
    participant DB as Database

    U->>UI: Click "Log out"
    UI->>API: POST /auth/logout {refreshToken, allDevices?} (Bearer access token if available)
    API->>DB: SELECT refresh_token WHERE token_hash = hash(refreshToken)

    alt Refresh token not found, expired or already revoked
        API-->>UI: 204 No Content (nothing changed)
    else Active refresh token found
        opt Valid access token present
            API->>API: Compare token owner with access token user_id
            alt Owner mismatch
                API->>DB: INSERT audit_log (security violation)
                API-->>UI: 403 Forbidden
                UI-->>U: Access denied
            end
        end

        API->>DB: BEGIN TRANSACTION
        alt Log out of all devices
            API->>DB: UPDATE refresh_token SET revoked_at = NOW() WHERE user_id AND revoked_at IS NULL
        else Current session only
            API->>DB: UPDATE refresh_token SET revoked_at = NOW() WHERE id
        end
        opt Valid access token present
            API->>DB: INSERT token_denylist (jti, expires_at of access token)
        end
        API->>DB: INSERT audit_log (action: LOGOUT, actor_id)
        API->>DB: COMMIT
        API-->>UI: 204 No Content
    end

    UI->>UI: Delete access and refresh tokens from client storage
    UI-->>U: Redirect to Login page

    Note over API,DB: On every later request the auth filter rejects a jti found in token_denylist
```

---

## Global Exception Flow

> **Caution:** This flow applies to **all use cases** whenever a system or network failure occurs at any step.

```mermaid
sequenceDiagram
    actor U as User (Any Role)
    participant UI as Client Application
    participant API as Backend API
    participant DB as Database

    U->>UI: Perform any action
    UI->>API: API Request
    API->>DB: Database operation

    alt System or network failure
        DB--xAPI: Connection error, timeout, or constraint violation
        API->>API: Catch exception
        API->>DB: ROLLBACK transaction (if active)
        Note over DB: No changes persisted
        API-->>UI: 500 "Unable to complete the operation"
        UI-->>U: "Unable to complete the operation, please try again later."
    end
```
