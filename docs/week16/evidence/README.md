# Week 16 Evidence

No passwords, cookies, session IDs, CSRF tokens, screenshots, or password hashes are committed.

- Follow the [Week 16 full step guide](../step_guide.md) for the automated run, browser acceptance scenarios, and screenshot checklist.
- Maven results: `target/surefire-reports/` generated locally are not source evidence and are not committed.
- Automated source: `src/test/java/com/corales/webdev2/PetServiceUnitTests.java`, `Week16ApiSecurityTests.java`, and `Week16MySqlTransactionTests.java`.
- Browser run: isolated H2, 2026-12-09, fictional accounts. Successful login/CRUD/intake observations are summarized in [test_report.md](../test_report.md).
- MySQL: not executed in this environment. `INFOMAN1 week16/` should hold shared DBA evidence and actual SQL transaction output if the database owner executes it.
- Known limitation: the MySQL test pair is intentionally skipped unless `W16_MYSQL_URL` is configured with a disposable `week16` database.
