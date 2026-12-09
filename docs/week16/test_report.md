# Week 16 Test Report

- Branch: `week16`
- Test date: 2026-12-09
- Operating system: Windows
- Java target: 17
- Workspace JDK: 21.0.8
- Maven command: `./mvnw.cmd test`

## Automated results

The complete Maven suite reported:

- Total discovered: 28
- Executed/passed: 26
- Failures: 0
- Errors: 0
- Skipped: 2
- `BUILD SUCCESS`

Breakdown:

| Suite | Tests | Result |
|---|---:|---|
| `PetRestApiIntegrationTests` | 6 | Pass |
| `PetServiceUnitTests` | 3 | Pass |
| `SecurityIntegrationTests` | 9 | Pass |
| `Week14ApiIntegrationTests` | 3 | Pass |
| `Week16ApiSecurityTests` | 5 | Pass |
| `Week16MySqlTransactionTests` | 2 | Skipped without `W16_MYSQL_URL` |

## MySQL transaction evidence

Live MySQL execution was not available because no disposable `week16` environment variables or confirmed DBA credentials were present. The MySQL test methods are discovered and gated as skipped; they are not claimed as executed.

Two methods are implemented for the required cases:

1. Successful pet/owner/visit intake commit.
2. Duplicate-owner post-write failure and independent pre/post rollback-state checks.

The test requires a URL whose database name contains `week16`, uses `ddl-auto=validate`, and does not run a test transaction wrapper.

## Browser acceptance

The application was run with isolated H2 and fictional local reader/manager accounts. Browser execution passed manager login, pet list/detail, create, update, custom delete dialog/delete, reader login and role hiding, required-field validation, and atomic new-patient intake. It also observed sign-out. No credentials or cookies were retained in documentation.
