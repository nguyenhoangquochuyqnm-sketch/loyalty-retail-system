# Contribution Guide

Thank you for contributing to the **Retail Loyalty & Reward Points Management System**! This guide outlines our collaboration workflow, branching model, commit conventions, code style, and pull request procedures.

---

## 1. Branching Model — GitHub Flow

We adhere to the **GitHub Flow** model:

- The `main` branch is always stable, deployable, and passing all automated tests. **Direct pushes to `main` are strictly forbidden.**
- For every new feature, bug fix, or documentation update, create a dedicated branch from `main`:
  ```bash
  git checkout main
  git pull origin main
  git checkout -b feature/point-redemption-locking
  ```
- Use the following branch naming conventions:
  - `feature/<short-description>`: New functional capabilities
  - `fix/<short-description>`: Bug and defect fixes
  - `refactor/<short-description>`: Code improvements without behavior changes
  - `docs/<short-description>`: Documentation changes (API specs, diagrams, README)
  - `test/<short-description>`: Unit, integration, or E2E test additions
  - `chore/<short-description>`: Tooling, dependency, or CI/CD updates
- Once a Pull Request is approved and merged, delete the remote and local feature branches to keep the repository clean.

---

## 2. Commit Conventions — Conventional Commits

All commit messages must adhere to the [Conventional Commits](https://www.conventionalcommits.org/) specification:

```
<type>(<scope>): <short summary>

[optional detailed description explaining motivation and technical approach]

[optional footer: e.g., Closes #42]
```

### Commit Types

| Type       | When to Use                                                        |
| ---------- | ------------------------------------------------------------------ |
| `feat`     | Adding a new feature or business capability                        |
| `fix`      | Resolving a bug or defect                                          |
| `docs`     | Documentation updates (README, API specification, ERD, diagrams)   |
| `refactor` | Restructuring existing code without modifying functional behavior  |
| `test`     | Adding, updating, or fixing automated tests                        |
| `chore`    | Build scripts, dependencies, configuration, or CI pipeline changes |

### Recommended Scopes

- `auth`: Authentication, registration, OTP, JWT token lifecycle
- `pos`: Cashier POS workflows, member QR identification
- `invoice`: Draft invoice lifecycle, line items, payment confirmation
- `rule-engine`: Earning rule evaluation, category and time-window conditions
- `tier`: Membership tier evaluation, upgrades, downgrades, history
- `wallet`: Balance cache management, optimistic locking
- `ledger`: Append-only point transactions, FIFO lot expiry allocation
- `reward`: Reward catalog, stock management
- `voucher`: Voucher issuance, lock reservation (`PENDING_USE`), redemption
- `store`: Store branch management, manager and cashier assignments
- `report`: Business analytics, revenue, point statistics, tier distributions
- `audit`: Privileged operation tracking, security audit logs
- `infra`: Docker, MySQL, Redis, Liquibase, build tooling

### Examples

```bash
feat(redemption): implement atomic transaction lock and idempotency key for voucher redemption
fix(auth): rotate refresh token and handle expired access token gracefully
feat(pos): enforce member QR identification prior to draft invoice creation
fix(voucher): release temporary reservation lock when draft invoice is cancelled
docs(erd): update ledger_allocation and wallet versioning in ERD documentation
```

---

## 3. Pull Request (PR) Workflow

1. Provide a clear PR description detailing what was changed, the motivation, the affected business flow, and testing evidence.
2. Keep PRs small, focused, and scoped to a single logical objective for easier review and safe rollback.
3. Link related GitHub issues in the PR description using `Closes #<issue-number>`.
4. Ensure all CI automated checks (compilation, Checkstyle, ESLint, unit tests) pass before requesting a review.
5. Merges into `main` are performed exclusively using **Squash and merge** to maintain a linear and readable commit history on `main`.

---

## 4. Issues & Business Flow Labels

When filing issues on GitHub:

- **Bug Reports:** Provide clear steps to reproduce, expected vs. actual behavior, actor role/context, and relevant logs or error payloads.
- **Feature Requests:** Provide a clear description of the new capability, business motivation, and acceptance criteria.
- **Categorization Labels:** Tag issues and PRs with their corresponding business flow:
  - `flow-a-auth`: Flow A — Member Registration & Identification
  - `flow-b-invoicing`: Flow B — POS Invoicing & Point Accumulation
  - `flow-c-tiers`: Flow C — Tier Progression & Management
  - `flow-d-redemption`: Flow D — Point Redemption for Vouchers
  - `flow-e-voucher-pos`: Flow E — Voucher Application at POS
  - `flow-f-admin-reporting`: Flow F — Admin Configuration, Audit & Reporting
  - Cross-cutting labels: `backend`, `frontend`, `security`, `infra`, `docs`.

---

## 5. Code Style & Quality Standards

- **Backend (Java / Spring Boot):**
  - Adhere to JHipster / Spring Boot standards and naming conventions.
  - Run Checkstyle before pushing changes:
    ```bash
    ./mvnw checkstyle:check
    ```
- **Frontend (React / TypeScript):**
  - Adhere to ESLint and Prettier formatting rules.
  - Run linter checks before committing:
    ```bash
    npm run lint
    ```
- **Automated Tests:**
  - Execute backend and frontend test suites locally:
    ```bash
    ./mvnw test
    npm test
    ```

---

## 6. Pre-PR Submission Checklist

Before opening a Pull Request, verify the following:

- [ ] Project builds cleanly without errors (`./mvnw clean compile` and `npm run build`)
- [ ] All automated unit and integration tests pass (`./mvnw test` and `npm test`)
- [ ] Code adheres to Checkstyle and ESLint standards without warnings
- [ ] No lingering debug code, temporary breakpoints, or `console.log` statements remain
- [ ] Relevant documentation (API spec, README, ERD, sequence diagrams) is updated if schemas, contracts, or business rules changed
- [ ] No hardcoded passwords, tokens, or sensitive credentials are introduced
