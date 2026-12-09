# Week 17 Deployment Lecture

## Deployment topology

The release is a single Spring Boot origin: Spring serves `index.html`, CSS, vanilla JavaScript, and `/api/**` on the same host and port. This simplifies session authentication because the browser uses same-origin credentials and receives an `HttpOnly`, `SameSite=Lax` session cookie. HTTPS deployment sets `SESSION_COOKIE_SECURE=true`. A separate frontend is not required; if selected, `APP_CORS_ALLOWED_ORIGIN` must name exactly one HTTPS origin and credentials/CSRF/cookie behavior must be tested. CORS is not broad or wildcard.

The server is behind a trusted proxy only if TLS is terminated upstream. `SERVER_FORWARD_HEADERS_STRATEGY=framework` is documented for that topology; it is not enabled blindly. Health `/api/health` proves the application can execute a database repository read. It does not expose internals or replace workflow UAT.

## Database release strategy

The DBA owns schema installation. `database/week17-mysql.sql` creates a disposable schema and tables for `app_user`, `pet`, `pet_owner`, and `vet_visit`, then grants an application identity only data DML privileges. It receives no `ALTER`, `DROP`, `CREATE`, or `TRUNCATE`. Runtime uses `ddl-auto=validate`, secrets remain environment variables, and account bootstrap creates missing fictional accounts without replacing existing passwords or roles.

The MySQL script and application mappings must be reviewed together. An actual operator must choose a database name and run the script in a clean disposable database before starting the release.

## UAT and recovery

Six release scenarios were executed against the packaged JAR and a disposable H2 file database: anonymous protection, manager create, reader read/denial, filter/pagination, successful and failed intake, logout, and restart persistence. The failed duplicate-microchip intake returned `409` and left no duplicate-name row. Restart on the same database file returned the created record.

The rehearsal limitation is that H2 is not MySQL. Live MySQL constraints and privilege behavior could not be claimed without DBA credentials. Recovery is: restore/retain a reviewed database backup, stop the app, repair schema in the DBA process, then restart and rerun UAT.

## Handoff

The setup guide names prerequisites, variables, SQL order, build/start commands, account provisioning, health verification, and troubleshooting. The API guide and user guide describe current routes and roles. Release evidence records actual outcomes and no secret material. The live MySQL/HTTPS environment is the remaining operator-dependent acceptance gate.
