# Week 15 evidence

The local terminal capture [Invalid_201.png](./Invalid_201.png) records a fictional manager-created pet returning HTTP 201. It contains no credential value, session cookie, or CSRF token. This is local API evidence and does not verify MySQL deployment.

Session cookies, CSRF tokens, real credentials, and password hashes are not included.

## Automated security/API evidence

`SecurityIntegrationTests` executes real Spring Security form login and session handling with test-only accounts and H2. It verifies anonymous `401`, valid/invalid authentication, BCrypt matching, reader access and valid-CSRF role denial, manager CRUD success, missing/invalid-CSRF rejection, login CSRF rejection, and logout invalidation. The detailed requests, response codes, identities, and persisted-row outcomes are recorded in [security_tests.md](../security_tests.md).

The existing CRUD and `PetRestApiIntegrationTests` suites are included in the targeted run to verify secured CRUD and atomic intake did not regress. Those test classes use independent in-memory H2 databases. This does not demonstrate MySQL grants, MySQL persistence, or a live SQL rollback.

The complete Maven suite passed **18 tests, 0 failures, 0 errors** on this branch: 9 security tests and 9 existing CRUD/API regressions.

## Local UI evidence

A temporary H2-backed browser run served the application at `http://localhost:8080/` with fictional process-local accounts:

- The anonymous page showed the sign-in form; the protected current-user check returned the UI to the sign-in state.
- Manager login succeeded; the UI displayed `clinic-manager-ui · MANAGER` and loaded the dashboard.
- Pet and owner create/edit forms accepted changes and displayed the API-confirmed success messages.
- Manager sign-out returned to the sign-in form. Reader login succeeded; the UI displayed `clinic-reader-ui · READER`, loaded read-only lists, and kept all `[data-manager-only]` sections hidden.

The browser automation adapter interrupted native delete-confirm dialogs and marked those browser requests aborted, so this run is not used as delete status evidence. Authorized delete and post-delete row counts are instead verified by `SecurityIntegrationTests` with manager session/CSRF requests. That test class also verifies reader write denial with valid CSRF and unchanged H2 row counts. No screenshot was created. Do not claim this H2 browser run as MySQL evidence.

Do not record tokens, cookies, password values, or password hashes in DevTools captures.

## MySQL evidence status

Live MySQL is not verified in this environment. The read-only query template [mysql-verification.sql](./mysql-verification.sql) can check that fixture accounts have role values and BCrypt-shaped hashes without selecting hash contents, and can compare a fabricated test marker's row count after allowed/denied operations. Execute it only against a disposable lab database and record the actual output after execution; do not present this template as an executed result.
