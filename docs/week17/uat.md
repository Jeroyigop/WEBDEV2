# Week 17 Release UAT

## Environment

- Packaged JAR: `target/webdev2-0.0.1-SNAPSHOT.jar`
- Rehearsal: H2 file database because no disposable MySQL server credentials were available
- Java: 21.0.8 running Spring Boot 4.1.1
- Test data: fictional `week17-reader`, `week17-manager`, and `*.example.test` records
- Evidence date: 2026-12-09
- No passwords, cookies, CSRF values, or password hashes are retained.

| ID | Scenario | Actual result |
|---|---|---|
| U1 | Anonymous protected read | `GET /api/pets` returned `401` |
| U2 | Authorized manager CRUD | Manager login returned `MANAGER`; create returned pet ID `1`; filter/report returned 1 record, page size 5 |
| U3 | Read-only reader denial | Reader login returned `READER`; authenticated read returned `200`; authenticated mutation returned `403` |
| U4 | Report/filter/pagination | `GET /api/pets?page=0&size=5&sort=name,asc&species=Rabbit` returned `200` with `totalElements=1` |
| U5 | Transaction success/failure rollback | Intake with microchip `W17-INTAKE-001` committed pet ID `2`; duplicate microchip retry returned `409`; duplicate-name count after retry was `0` |
| U6 | Logout and restart persistence | Logout returned `204`; application stopped and restarted with the same database file; manager login succeeded and pet ID `1` was returned |

## Packaged smoke

- Frontend `/` returned `200`
- `/api/health` uses a database repository count and is public
- `/api/csrf` returned `200` and issued a session cookie
- The final build source includes health verification

## Defect finding

The release-rehearsal launch initially used the fixed MySQL driver with an H2 URL and failed dialect resolution. Root cause: conflicting datasource driver configuration. Resolution: the packaged rehearsal explicitly set `SPRING_DATASOURCE_DRIVER_CLASS_NAME=org.h2.Driver` and `SPRING_JPA_DATABASE_PLATFORM=org.hibernate.dialect.H2Dialect`. No source defect was found. The release remains documented to use MySQL and `validate` for the real deployment.

## Regression boundary

The packaged H2 rehearsal proves executable startup, same-origin static assets, authentication, CSRF, role authorization, filtering/pagination, transaction behavior, and restart persistence. It is not MySQL constraint evidence. Live MySQL execution remains a deployment DBA/maintainer gate.
