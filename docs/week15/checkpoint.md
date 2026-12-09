# Week 15 — F3 Checkpoint

## Branch, continuity, and setup

This cumulative `week15` branch continues the submitted `week14` Pet Clinic application. Existing Pet/Owner CRUD, visit relationships, and atomic new-patient intake remain in place. The project uses Spring Boot `4.1.1`, Spring Security `7.1.1`, Java target `17`, and Maven Wrapper `3.9.16`; the workspace JDK is `21.0.8`. Spring Security and its test support are managed by the Spring Boot parent. JSON serialization follows the Spring Boot 4 Jackson starter.

The application now requires an app database account (default name `webdev2_app`) and a locally supplied `MYSQL_PASSWORD`. Hibernate runs with `ddl-auto=validate`, not auto-update. Before startup, an administrator must create `app_user` and grant the app account only `SELECT`, `INSERT`, `UPDATE`, and `DELETE` on the selected lab database. The MySQL DDL/grant template is [database/week15-security.sql](../../database/week15-security.sql). Replace its password placeholder only in a local/private administrator workflow; never commit a real password or use the application's account as root. If `MYSQL_DATABASE` is changed, use that same schema name in the grant statement.

Set fictional account values only in the current PowerShell process. Passwords are read without echo and are not stored in `setx`, source files, command-line arguments, Postman collection values, or screenshots:

```powershell
$env:MYSQL_DATABASE = "webdev2_lab7"
$env:MYSQL_USER = "webdev2_app"
$env:MYSQL_PASSWORD = (Read-Host "Database app password" -AsSecureString | ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
$env:APP_READER_USERNAME = "clinic-reader"
$env:APP_READER_PASSWORD = (Read-Host "Fictional reader password (12+ characters)" -AsSecureString | ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
$env:APP_MANAGER_USERNAME = "clinic-manager"
$env:APP_MANAGER_PASSWORD = (Read-Host "Fictional manager password (12+ characters)" -AsSecureString | ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
$env:SESSION_COOKIE_SECURE = "false"
.\mvnw.cmd spring-boot:run
```

The account bootstrap only creates an account if absent. It hashes passwords with BCrypt, requires a password length of at least 12, and rejects a configured account whose existing role conflicts. It does not reset existing passwords. To use HTTPS, set `SESSION_COOKIE_SECURE=true`. Do not reuse the H2-only integration test accounts in a real profile.

## Run and test

Browse to `http://localhost:8080/`. Sign in with a locally provisioned account. Readers can list/detail records but cannot write; managers can use the existing CRUD and intake controls. The app/API default to same-origin. Although the existing exact `http://localhost:3000` CORS mapping remains for preflight/configuration compatibility, the Week 15 UI uses same-origin credentials and does not claim that cross-origin session requests work.

Run the security and prior CRUD regressions:

```powershell
.\mvnw.cmd '-Dtest=SecurityIntegrationTests,Week14ApiIntegrationTests,PetRestApiIntegrationTests' test
```

The full Maven suite passed **18 tests, 0 failures, 0 errors** (9 security tests, 3 Week 14 tests, and 6 prior API regressions). The automated tests use isolated H2, not MySQL. The updated Postman collection is [api_tests.json](../../api_tests.json); configure `managerUsername`, `managerPassword`, `readerUsername`, and `readerPassword` as local/secret environment variables, run the manager setup before CRUD, and run the reader role folder after manager CRUD. Its collection script adds the in-memory CSRF token to state-changing requests.

## API and security contract

See [API.md](../../API.md) for all Week 11–15 endpoints and status codes. Week 15 adds `GET /api/csrf`, `POST /api/login`, `GET /api/me`, and `POST /api/logout`. `GET` APIs require `READER` or `MANAGER`; other `/api/**` methods require `MANAGER`. Login, logout, and other mutations require the current session CSRF token. Anonymous protected requests return JSON `401`; an authenticated role denial returns JSON `403` when the request includes a valid token. An expired session returns a sign-in prompt in the UI rather than a JSON parse error.

The UI refreshes the CSRF token after authentication state changes and keeps it in memory. The session cookie is `HttpOnly` and `SameSite=Lax`; secure cookies are enabled via configuration for HTTPS. The frontend doesn't store credentials or session IDs in local storage. All user-visible API messages use text content, not server-provided HTML.

## Requirement/evidence map

| Requirement | Implementation | Evidence |
|---|---|---|
| BCrypt hashes and fixed role assignment | `AppUser`, `AppRole`, `AppUserDetailsService`, `LocalAccountBootstrap` | Hash-match test; account provisioning instructions |
| Anonymous `401`, role `403` | `SecurityConfig` and JSON handlers | Security matrix cases 1, 4–5 |
| Manager mutation and reader denial | API request authorization and role-aware controls | Cases 5–10, browser evidence in [evidence/README.md](./evidence/README.md) |
| Session login/logout and CSRF lifecycle | Security filter chain, `/api/csrf`, login/logout form flows | Cases 2–3, 9–12 |
| Safe DB runtime identity | `${MYSQL_USER:webdev2_app}`, schema validation, administrator grant template | [database/week15-security.sql](../../database/week15-security.sql) |
| Workflow continuity | Existing transactional intake and Week 14 CRUD | Week 14 integration regression included in the targeted suite |

## Known gaps and defects

1. The MySQL server/account and live SQL row comparisons were not available during this implementation session. H2 test results are not claimed as MySQL evidence. Run the DBA script and the read-only verification queries in [evidence/mysql-verification.sql](./evidence/mysql-verification.sql) on a disposable lab database before claiming that verification.
2. The clinic data is shared across the two roles. There is no user-owned record model, so per-user ownership checks are not applicable to this application.
3. There is no public registration or password-reset flow; local account lifecycle is handled out of band.
4. No screenshots or session cookies are committed.

## Changed contract and INFOMAN1 cross-reference

The corresponding INFOMAN1 domain remains the `pet`, `pet_owner`, and `vet_visit` schema; Week 14's atomic intake transaction remains the business operation. Access control is application-level and does not replace least-privilege MySQL grants. The database account provisioning template is app-specific; use it only in the WEBDEV2 lab database and coordinate any shared database access changes with the INFOMAN1 Week 15 owner.
