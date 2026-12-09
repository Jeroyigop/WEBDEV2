# Week 17 F5 Release Checkpoint

## Release state

- Branch: `week17`
- Base commit/state: existing submitted source plus Week 17 release changes
- GitHub source location: submit the `week17` branch URL
- Application version: `0.0.1-SNAPSHOT`
- Artifact: `target/webdev2-0.0.1-SNAPSHOT.jar`
- Schema release: `database/week17-mysql.sql`
- Schema revision: Week 17 MySQL review
- Deployment/rehearsal: local packaged Spring Boot on `http://localhost:8080`, H2 file database

## Changes in the Week 17 release

- Added public `/api/health` database smoke check.
- Made CORS origin configurable to one exact environment origin.
- Added forwarded-header configuration and secure-cookie guidance.
- Added reviewed MySQL DDL and least-privilege grant template.
- Added setup, API, user, UAT, lecture, and evidence handoff documents.

## Fixed defects

- Packaged H2 rehearsal now documents explicit driver/dialect variables after the first launch exposed an environment mismatch.
- No application code defect was found in the successful UAT run.

## Known limitations

- Remote hosting was not available; this environment provides an adequately evidenced local packaged rehearsal.
- Live MySQL DBA execution and HTTPS/proxy deployment were not available.
- CORS is configured exactly for the test/deployment origin; a separate frontend is not the default.
- H2 persistence evidence does not replace MySQL constraint verification.

## Recovery strategy

- Stop the application.
- DBA restores/retains schema and data backup.
- DBA reviews and applies SQL from `database/week17-mysql.sql`.
- Operator grants DML only to the runtime account.
- Restore environment variables and secret values outside source control.
- Restart the packaged JAR.
- Re-run health, login, role, CRUD, intake rollback, and restart-persistence UAT.

## Final recording outline for week18

1. 0:00–0:20 show branch and packaged artifact.
2. 0:20–1:00 explain same-origin deployment topology and HTTPS/cookie/CORS decision.
3. 1:00–1:30 show clean build and environment/schema separation.
4. 1:30–2:30 live login, reader protection, and manager CRUD.
5. 2:30–3:30 filter/report and atomic intake success/failure.
6. 3:30–4:00 restart persistence and logout.
7. 4:00–4:30 recovery limitation and MySQL/HTTPS operator requirements.

Use running software for the final recording; do not substitute slides.
