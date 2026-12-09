# Week 17 Setup and Deployment

## Release identity

- Branch: `week17`
- Base: the existing submitted application
- Application version: `0.0.1-SNAPSHOT`
- Java: target 17; rehearsal JDK 21.0.8
- Spring Boot: 4.1.1
- Database release: `database/week17-mysql.sql`
- Packaged artifact: `target/webdev2-0.0.1-SNAPSHOT.jar`
- Rehearsal date: 2026-12-09

## Prerequisites

- JDK 17 or compatible
- Maven Wrapper included (`mvnw.cmd` on Windows)
- MySQL 8.x for production rehearsal, or a disposable local H2 rehearsal
- Open local port 8080
- DBA access for schema installation

Do not expose MySQL publicly. The runtime application account receives only `SELECT`, `INSERT`, `UPDATE`, and `DELETE`.

## Clean build

On a clean checkout:

```powershell
git switch week17
.\mvnw.cmd clean verify
```

The Maven build creates `target/webdev2-0.0.1-SNAPSHOT.jar`. It is the packaged executable to run, not an IDE target or assumed `app.jar`.

## MySQL install order

The DBA separates installation from runtime:

1. Create a new disposable database.
2. Execute `database/week17-mysql.sql` as DBA.
3. Replace local password placeholders outside source control.
4. Run a least-privilege runtime account with no DDL privileges.
5. Provision fictional reader/manager credentials in environment variables.
6. Start the application with `spring.jpa.hibernate.ddl-auto=validate`.

Do not execute schema changes with the application runtime account.

## Required environment variables

| Variable | Purpose |
|---|---|
| `MYSQL_DATABASE` | Database name |
| `MYSQL_USER` | Restricted runtime database account |
| `MYSQL_PASSWORD` | Runtime database password |
| `APP_READER_USERNAME` | Fictional reader bootstrap name |
| `APP_READER_PASSWORD` | Fictional reader password, 12+ characters |
| `APP_MANAGER_USERNAME` | Fictional manager bootstrap name |
| `APP_MANAGER_PASSWORD` | Fictional manager password, 12+ characters |
| `SESSION_COOKIE_SECURE` | `true` behind HTTPS; `false` only for plain HTTP local rehearsal |
| `SERVER_FORWARD_HEADERS_STRATEGY` | Set to `framework` only when a trusted HTTPS proxy forwards headers |
| `APP_CORS_ALLOWED_ORIGIN` | Exact HTTPS origin for a separate frontend; omit/empty for same-origin |

The tracked [.env.example](.env.example) contains placeholder names only. Never place real passwords in it.

## MySQL packaged start

Set variables in the local shell; do not pass secrets on command lines:

```powershell
$env:MYSQL_DATABASE="webdev2_week17_test"
$env:MYSQL_USER="webdev2_week17_app"
$env:MYSQL_PASSWORD=(Read-Host "DB password" -AsSecureString |
  ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
$env:APP_READER_USERNAME="week17-reader"
$env:APP_READER_PASSWORD=(Read-Host "Reader password" -AsSecureString |
  ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
$env:APP_MANAGER_USERNAME="week17-manager"
$env:APP_MANAGER_PASSWORD=(Read-Host "Manager password" -AsSecureString |
  ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
$env:SESSION_COOKIE_SECURE="false"
java -jar .\target\webdev2-0.0.1-SNAPSHOT.jar
```

For HTTPS deployment, set `SESSION_COOKIE_SECURE=true` and configure a trusted reverse proxy. For a separate frontend, set `APP_CORS_ALLOWED_ORIGIN` to exactly one HTTPS origin and test credentials/CSRF. This release intentionally uses same-origin credentials for the packaged static frontend.

## Verification

```powershell
curl.exe -i http://localhost:8080/
curl.exe -i http://localhost:8080/api/health
curl.exe -i http://localhost:8080/api/csrf
```

Expected: frontend `200`, health `200` JSON, and CSRF `200` JSON with a session cookie. Protected API reads without authentication return `401`.

## Local packaged rehearsal

H2 is an evidence-only rehearsal, not a MySQL substitute:

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:h2:file:C:/path/to/week17-db;MODE=MySQL;DB_CLOSE_ON_EXIT=FALSE"
$env:SPRING_DATASOURCE_USERNAME="sa"
$env:SPRING_DATASOURCE_PASSWORD=""
$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME="org.h2.Driver"
$env:SPRING_JPA_DATABASE_PLATFORM="org.hibernate.dialect.H2Dialect"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO="update"
java -jar .\target\webdev2-0.0.1-SNAPSHOT.jar
```

Stop and restart the same command to verify persisted records.

## Troubleshooting

- Login `401`: check fictional account environment values and role bootstrap.
- Mutation `403`: obtain a valid CSRF token and verify reader/manager role.
- `Unable to determine Dialect`: set the matching H2/MySQL driver and dialect overrides.
- Hibernate schema mismatch: stop the app and run DBA-reviewed DDL; do not use runtime `ddl-auto=update` for MySQL release.
- HTTPS session lost: verify proxy termination, forwarded-header trust, `SESSION_COOKIE_SECURE`, and same origin.
