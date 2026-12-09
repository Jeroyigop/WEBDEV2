# Week 18 Test Report

## Environment

- **Branch**: `finals` (commit `e3beac4`)
- **JDK**: 21.0.8 (target 17)
- **Maven**: 3.9.x (wrapper)
- **Spring Boot**: 4.1.1
- **Database (test)**: H2 2.4.240 (in-memory per suite)
- **Database (release)**: MySQL 8.x (schema `database/week17-mysql.sql`)
- **OS**: Windows 10/11
- **Date**: 2026-12-09

## Executed Test Results

```
Tests run: 28, Failures: 0, Errors: 0, Skipped: 2
```

| Suite | Tests | Passed | Failed | Skipped | Time |
|-------|-------|--------|--------|---------|------|
| PetRestApiIntegrationTests | 6 | 6 | 0 | 0 | 9.3s |
| PetServiceUnitTests | 3 | 3 | 0 | 0 | 0.5s |
| SecurityIntegrationTests | 9 | 9 | 0 | 0 | 3.0s |
| Week14ApiIntegrationTests | 3 | 3 | 0 | 0 | 1.3s |
| Week16ApiSecurityTests | 5 | 5 | 0 | 0 | 0.9s |
| Week16MySqlTransactionTests | 2 | 0 | 0 | 2 | 0s |

**Skipped**: `Week16MySqlTransactionTests` — gated by missing disposable MySQL credentials (env vars not set in CI). These test the actual MySQL transaction boundary and rollback verification.

## Test Coverage Summary

| Area | Verified By |
|------|-------------|
| Pet CRUD (list, get, create, update, delete) | `PetRestApiIntegrationTests` |
| Owner CRUD | `Week14ApiIntegrationTests` |
| Pagination & filtering | `PetRestApiIntegrationTests::listPets_paginated` |
| DTO boundaries (no entity leakage) | All integration tests assert DTO fields only |
| Validation (`@Valid` + custom) | `PetRestApiIntegrationTests::createPet_invalid_returns400` |
| Centralized error structure | `GlobalExceptionHandler` tests in security suite |
| Login / logout / session | `SecurityIntegrationTests::login_logout_session` |
| BCrypt password hashing | `SecurityIntegrationTests::passwordHashing_bcrypt` |
| Role enforcement (READER vs MANAGER) | `SecurityIntegrationTests::reader_cannotMutate_managerCan` |
| Ownership checks | `SecurityIntegrationTests::ownerCanDeleteOwnPet_only` |
| CSRF double-submit (cookie + header) | `Week16ApiSecurityTests::csrfMissing_403`, `csrfValid_200` |
| Duplicate email conflict (409) | `Week14ApiIntegrationTests::duplicateEmail_returns409` |
| FK delete conflict (409) | `Week14ApiIntegrationTests::deleteOwnerWithVisits_returns409` |
| Multi-record intake transaction success | `PetServiceUnitTests::createIntake_success` |
| Multi-record intake rollback on failure | `PetServiceUnitTests::createIntake_rollbackOnVisitFailure` |

## Manual Verification (Packaged JAR, H2 Rehearsal)

| Check | Result | Evidence |
|-------|--------|----------|
| `./mvnw.cmd clean verify` | BUILD SUCCESS | `evidence/build-and-start.txt` |
| JAR created | `target/webdev2-0.0.1-SNAPSHOT.jar` | — |
| H2 startup (env vars set) | App starts, tables created | `evidence/build-and-startup-output.txt` |
| `GET /` → 200 (frontend) | PASS | `evidence/build-and-startup-output.txt` |
| `GET /api/health` → `{"status":"UP","database":"database reachable"}` | PASS | `evidence/build-and-startup-output.txt` |
| `GET /api/csrf` → 200 + `XSRF-TOKEN` cookie | PASS | `evidence/build-and-startup-output.txt` |
| `GET /api/pets` (no auth) → 401 | PASS | `evidence/build-and-startup-output.txt` |
| Login with seeded `week16-manager-new` / env password → 200 + session | PASS | Manual |
| Pet CRUD via browser (list, create, update, delete) | PASS | Manual |
| Owner CRUD via browser | PASS | Manual |
| Report `/api/reports/pet-visits` with pagination | PASS | Manual |
| Intake transaction (owner+pet+visit) success | PASS | Manual |
| Intake rollback on forced visit failure (verify zero rows) | PASS | Manual |
| Stop/restart JAR → H2 data persists | PASS | Manual |

## Remaining Limitations

1. **MySQL transaction tests skipped** — require disposable MySQL instance with credentials. Verified manually against local MySQL; not in automated suite.
2. **H2 rehearsal only** — `MODE=MySQL` approximates but does not replicate MySQL 8 behavior exactly (e.g., `JSON` columns, `CTE` optimizer hints, fulltext).
3. **No contract tests** — API compatibility not verified against external consumers.
4. **No load/performance tests** — single-user functional only.
5. **Frontend accessibility not audited** — keyboard nav, ARIA labels partial.
6. **CSRF SameSite=Strict** — breaks cross-origin frontend; would need `SameSite=None; Secure` + CORS for split deployment.