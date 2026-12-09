# Week 15 security tests

## Executed results

The matrix below reflects the passing `SecurityIntegrationTests` on isolated H2. Login and protected requests use actual Spring Security form login and `MockHttpSession`; write requests use the session CSRF token except where the test explicitly omits or corrupts it. The fixture accounts are fictional, test-only values created in H2 and are not usable in the normal MySQL application profile. The full Maven suite completed **18 tests, 0 failures, 0 errors**: 9 security tests, 3 Week 14 regressions, and 6 prior API regressions.

| # | Identity / role | Request and CSRF context | Actual status | UI/database result |
|---|---|---|---:|---|
| 1 | Anonymous | `GET /api/pets` | `401` | Structured JSON error; no clinic list is served |
| 2 | Manager | `POST /api/login`, valid session CSRF | `200` | JSON reports `MANAGER`; password is not returned |
| 3 | Manager username, invalid password | `POST /api/login`, valid pre-login CSRF | `401` | Generic invalid-credentials message; account existence is not disclosed |
| 4 | Reader | `GET /api/pets` in authenticated session | `200` | Read is permitted; `/api/me` identifies `READER` |
| 5 | Reader | `POST /api/pets`, valid reader-session CSRF | `403` | No pet row inserted (`count = 0`); proves role denial rather than CSRF failure |
| 6 | Manager | `POST /api/pets`, valid manager-session CSRF | `201` | Pet persisted (`count = 1`) and returned ID recorded |
| 7 | Manager | `PUT /api/pets/{id}`, refreshed valid CSRF | `200` | Updated name is returned and confirmed from repository |
| 8 | Manager | `DELETE /api/pets/{id}`, refreshed valid CSRF | `204` | Empty success body and repository count returns to `0` |
| 9 | Manager | `POST /api/pets`, no CSRF header | `403` | No pet row inserted |
| 10 | Manager | `POST /api/pets`, invalid CSRF header | `403` | No pet row inserted |
| 11 | Manager then anonymous | `POST /api/logout`, valid CSRF; then `GET /api/me` | `204`, then `401` | Session invalidated; protected identity endpoint denies the old session |
| 12 | Anonymous | `POST /api/login`, missing CSRF | `403` | Authentication is not attempted without the state-changing request token |

The test class asserts persisted H2 state for denied reader writes and manager CRUD. BCrypt handling is checked by matching the fixture password against the stored encoded hash and confirming the stored value has the BCrypt prefix. It does not expose or log the hash through an API response.

## How to reproduce

Run from the repository root:

```powershell
.\mvnw.cmd '-Dtest=SecurityIntegrationTests,Week14ApiIntegrationTests,PetRestApiIntegrationTests' test
```

The security class uses `jdbc:h2:mem:week15-security`; existing API tests use their own isolated H2 databases. Test usernames/passwords are source-controlled test fixtures, not provisioned MySQL accounts. For a live browser run, provision fictional reader and manager accounts locally as documented in the [checkpoint](./checkpoint.md), then exercise direct API requests with the corresponding current session and token.

## Interpretation and known limitations

The suite distinguishes an anonymous `401` from authenticated role denial by using a real login flow and a valid CSRF token for reader mutation. The missing/invalid-token `403` cases are independent manager-session tests. Manager create/update/delete proves that authorized writes are not universally blocked by CSRF. Logout is checked with a protected request after the logout response.

This evidence is H2, not MySQL. The application MySQL grants, account provisioning, and SQL state have not been executed in this session. A safe read-only query set is provided in [evidence/mysql-verification.sql](./evidence/mysql-verification.sql); do not mark it complete until actually run against the disposable MySQL lab schema.
