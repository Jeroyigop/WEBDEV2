# Week 14 — F2 Checkpoint

## Branch, continuity, and setup

Branch: `week14`, created from the submitted `week13` branch. The cumulative application remains at the repository root.

The local project uses Spring Boot `4.1.1`, Java target `17` (workspace runtime `21.0.8`), and Maven Wrapper `3.9.16`. The MySQL server version remains unverified. The application is configured for MySQL on `localhost:3307`; the password is supplied only through the local `MYSQL_PASSWORD` environment variable.

The matching INFOMAN1 schema and one-time disposable Week 14 fixture are in `C:\Users\User\INFOMAN1\week13\schema.sql`, `C:\Users\User\INFOMAN1\week13\seed.sql`, and `C:\Users\User\INFOMAN1\week14\transactions.sql`. Prepare a fresh disposable `week14_lab` database with the documented INFOMAN1 transaction script before pointing this application at it. Do not run that fixture against `week13` or production; it is intended for a fresh lab database and includes seeded rows.

```powershell
$env:MYSQL_PASSWORD = "<set locally; never commit or share>"
$env:MYSQL_DATABASE = "week14_lab"
.\mvnw.cmd spring-boot:run
```

To run the regression and Week 14 integration tests (which use isolated H2 rather than MySQL):

```powershell
.\mvnw.cmd '-Dtest=PetRestApiIntegrationTests,Week14ApiIntegrationTests' test
```

Browse to `http://localhost:8080/`. Backend APIs and vanilla JS remain at the repository root. No frontend framework, browser-to-MySQL connection, or credential is used.

## Requirement → feature → test/evidence map

| Requirement | Feature/source | Verification | Result |
|---|---|---|---|
| Preserve Week 13 pet listing/detail/filter | `static/app.js`, `PetController`, `PetService` | `PetRestApiIntegrationTests` plus browser empty-state check | Pass on H2 |
| Create, edit, and delete pets | Pet form/list actions; `/api/pets` POST/PUT/DELETE | Week 14 integration tests and browser create/update | API pass; browser create/update pass |
| Create, edit, and delete owners | Owner form/list; `/api/owners` POST/PUT/DELETE | Week 14 integration test and browser create/update/delete | API and browser pass on H2 |
| Populate relationship choices with current records | `loadRelationshipOptions()` uses `/api/pets` and `/api/owners`; `POST /api/visits` submits IDs | Browser visit success; `visitSelectorsUsePersistedIdsAndHistoryBlocksParentDeletion` | Pass on H2 |
| Preserve input, avoid duplicate submit, and handle errors | Form submit handlers, `request()`, `finally`, error status regions | Browser duplicate intake preserved input; API tests cover `400`, `404`, `409`, `204` | Pass on H2 |
| Confirm delete and retain visit history | Pet/owner delete handlers and FK-to-409 mapping | Browser confirmed successful delete (`204`) and history conflict (`409`); integration test for both resources | Pass on H2 |
| Atomic new-patient workflow | `PetIntakeService.register`, one `POST /api/pet-intakes` | Browser and integration success; duplicate-email conflict asserts pet/visit rollback | Pass on H2 |
| Browser persistence and SQL cross-check on MySQL | MySQL datasource, MySQL verification queries | [evidence/mysql-verification.sql](./evidence/mysql-verification.sql) | Pending MySQL credentials/runtime access |
| Browser request/response trace and server-stopped recovery | Browser fetches and visible request-failure state | Captured mutation methods, JSON payloads, and response codes; stopped H2 server and observed `ERR_CONNECTION_REFUSED` with recovery message | Pass on H2 |

## Executed cases

The focused suite completed with **9 tests, 0 failures, 0 errors**: six Week 13 tests and three Week 14 tests. Detailed case outcomes and browser observations are in [evidence/README.md](./evidence/README.md). These are isolated H2 results; they do not prove MySQL configuration or live SQL state.

## Known gaps and defects

1. MySQL-backed application startup and database state checks have not been completed. The database password is not available in this tool session; do not request, disclose, or commit it. The browser request/response trace is textual; no screenshot was created.
2. The browser relationship option lists fetch up to 100 rows per resource; the current local schema is expected to remain within that cap for this project.
3. H2 tests verify transaction rollback under the test dialect. They do not replace the required MySQL/InnoDB rollback and SQL evidence.

## Change log

- Added owner entity, DTO, controller, service, and repository with create/list/detail/replace/delete endpoints.
- Added visit listing/creation with API-populated pet and owner selectors and FK-protected deletion policy.
- Added one transactional `/api/pet-intakes` endpoint that persists pet, owner, and first visit together.
- Expanded the root page to pet and owner CRUD, visit relationship entry, intake, explicit pending/error/success states, and safe value rendering.
- Updated [API.md](../../API.md), the Postman collection [api_tests.json](../../api_tests.json), and added Week 14 evidence guidance.
