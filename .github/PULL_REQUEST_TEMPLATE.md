## Description

<!-- Provide a concise summary of the change, the rationale behind it, and how it addresses the requirement. -->

## Related Business Flow

<!-- Select all business flows directly impacted by this Pull Request: -->

- [ ] Flow A — Member Registration & Identification (Auth / QR)
- [ ] Flow B — POS Invoicing & Point Accumulation (Rule Engine)
- [ ] Flow C — Tier Progression & Management
- [ ] Flow D — Point Redemption for Vouchers (Transaction Lock)
- [ ] Flow E — Voucher Application at POS (Reservation Lock)
- [ ] Flow F — Admin Configuration, Audit & Reporting
- [ ] Cross-cutting / Infrastructure / Tooling

## Type of Change

- [ ] `feat` — New feature or business capability
- [ ] `fix` — Bug fix or defect resolution
- [ ] `refactor` — Code refactoring without behavioral modification
- [ ] `docs` — Documentation update (API spec, README, diagrams, ERD)
- [ ] `test` — Adding or updating test suites
- [ ] `chore` — Build configuration, dependencies, or CI/CD updates

## Testing Performed

<!-- Detail the testing procedures undertaken to verify that the change behaves correctly. -->

- [ ] Manual testing on local environment
- [ ] Unit and integration tests passed (`./mvnw test`, `npm test`)
- [ ] API endpoint contract verified against `api_specification.md`

## Related Issue

Closes #

## Submission Checklist

- [ ] Project builds cleanly without lint or checkstyle warnings (`./mvnw checkstyle:check`, `npm run lint`)
- [ ] All automated tests pass without regressions
- [ ] Self-reviewed the diff prior to requesting peer review
- [ ] Relevant documentation (API spec, README, ERD, sequence diagrams) updated if models or contracts were modified
- [ ] Concurrency and transaction safety verified (optimistic lock `@Version`, Redis lock, or append-only ledger rules where applicable)
- [ ] No hardcoded secrets, test credentials, or unwanted debug statements (`console.log`) remain
