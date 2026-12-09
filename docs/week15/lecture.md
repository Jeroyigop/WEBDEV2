# Week 15 — F3: Authentication and Authorization

## Permission matrix and boundary

The Pet Clinic holds shared clinic records, not user-owned records. The project therefore uses two fixed roles and has no per-user object-ownership rule:

| Role | Pet, owner, visit, and intake access |
|---|---|
| `READER` | Read/list/detail/report endpoints only |
| `MANAGER` | All reads and all writes, including CRUD, visit creation, and atomic intake |
| Anonymous | Public static UI, CSRF bootstrap, and login only; protected APIs return JSON `401` |

Authorization is enforced by Spring Security before controllers and services. Hiding manager forms and row actions for a reader is a usability feature, not a security boundary. A direct `POST`, `PUT`, `PATCH`, or `DELETE` is still rejected for a reader, and a valid CSRF token is used in the test so the `403` proves role enforcement rather than a missing token. Database grants are separate: the app connects as a limited MySQL account, while clinic roles are application identities.

## Authentication and password handling

`AppUserDetailsService` loads a persisted account from `app_user`; the configured `PasswordEncoder` is `BCryptPasswordEncoder`. Accounts have a fixed `READER` or `MANAGER` enum role. The API has no public registration endpoint, does not accept a role from the browser, and never returns `AppUser` or a password hash. Failed login uses the same generic response for an unknown account and a wrong password. The optional startup provisioner creates missing fictional accounts from process environment variables and hashes the supplied password; it does not log secrets or overwrite an existing account's password.

Provisioning requirements and the least-privilege database setup are in the [checkpoint](./checkpoint.md). Set the app DB username/password locally. Do not use root for the application connection. Use a minimum 12-character password for each fictional application account and enter it through a local secret prompt or secret manager; do not put real passwords in a checked-in file, Postman export, or screenshot.

## Session, CSRF, and CORS

The application uses a server-side Spring Security session. After login, the browser receives the container's `HttpOnly` session cookie; it does not read or persist the session identifier. The cookie uses `SameSite=Lax`; configure `SESSION_COOKIE_SECURE=true` when serving over HTTPS. The default local HTTP setting is intentionally not Secure so localhost development works. Session expiry is 30 minutes.

`GET /api/csrf` exposes the configured `X-CSRF-TOKEN` name and current token for the browser. The CSRF token is stored server-side with the session and kept only in the JavaScript module's memory. The UI sends it on login, logout, and all other state-changing requests, and refreshes it after login and logout. Spring Security's CSRF filter remains enabled. A missing/invalid token can produce `403`; a role test must first establish a valid authenticated session and send a valid CSRF token.

CORS is not authentication. The application defaults to a same-origin UI and API. The existing narrowly configured `http://localhost:3000` CORS mapping is retained, but the Week 15 browser helper intentionally uses `credentials: "same-origin"`; that mapping alone does not make the session UI work across origins. A second origin would require `credentials: "include"`, explicit origin and cookie configuration, and browser testing. No wildcard credentialed origin is used. Static JS never stores session IDs or passwords in local storage.

## Security configuration walkthrough

`SecurityConfig` defines the `SecurityFilterChain` and `BCryptPasswordEncoder`. Its route matchers allow only the static page and CSRF/login/logout bootstrap paths without a role, require either clinic role for API GETs, require `MANAGER` for other API methods, and deny unmatched paths. The login success/failure handlers return JSON rather than redirecting fetch to HTML. The entry point and access-denied handler return the application's JSON error shape with `401` and `403`. Logout is a CSRF-protected POST and returns an empty `204` after invalidating the session.

`AppUserDetailsService` and Spring Security's DAO authentication read the stored BCrypt hash. `CsrfController` returns only the current header name/token; `CurrentUserController` returns the safe username/role pair. `LocalAccountBootstrap` has fixed role inputs and is the only supported local seed path. `AppUser` is never an API response.

The UI first checks `/api/me`. A `401` returns it to sign-in and clears loaded clinic records from the DOM. Login success loads current data from the API; role-aware controls only appear for managers. A session-expiry `401` prompts a new sign-in instead of attempting to parse a login page. A `403` explains that the operation was forbidden or its CSRF token was invalid. API-provided content is rendered as text, not HTML.

## API payload and validation responsibilities

Pet and owner create payloads contain only editable fields; server-generated IDs and internal user fields are not sent. Pet and owner replacement uses `PUT` with the complete editable representation; the existing Pet `PATCH` endpoint changes only the documented supplied fields. `204` responses have no JSON body; the shared browser request helper does not call `response.json()` for `204`.

HTML required/type/length checks provide immediate input feedback. DTO Bean Validation is authoritative at the HTTP boundary. Database unique constraints and foreign keys remain the final integrity authority under concurrency. The API translates validation/not-found/conflict failures into safe structured JSON and does not return SQL, password hashes, or stack traces. The existing delete policy rejects a pet or owner referenced by visit history with `409` rather than cascading away business records.

The `POST /api/pet-intakes` endpoint remains a single manager-only business operation. `PetIntakeService.register` owns one `@Transactional` boundary for the pet, owner, and first-visit writes. A later owner/email uniqueness failure escapes the service and rolls back earlier writes; the browser never sends two independent write requests for this workflow. The unique database constraints provide concurrency protection for duplicate identifiers.

## Executed diagnosis

The Week 15 security integration class exercises real form login and a session, then distinguishes anonymous `401`, invalid-password `401`, reader read access, valid-CSRF reader mutation denial (`403`), missing/invalid-CSRF denial (`403`), manager CRUD persistence (`201`/`200`/`204`), and logout invalidation (`204` followed by `401`). Test-only accounts use isolated H2 and test-only values. The test result and UI observations are summarized in [security_tests.md](./security_tests.md) and [evidence/README.md](./evidence/README.md).

H2 evidence is not MySQL evidence. Existing intake and CRUD workflows remain regression-tested against H2; a live MySQL row/grant comparison is still marked pending until run against the disposable lab database.
