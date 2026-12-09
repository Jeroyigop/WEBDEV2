# Week 16 F4 Checkpoint

## Feature-complete status

The cumulative application retains Week 14 CRUD/intake and Week 15 authentication/authorization. Week 16 adds:

- Three isolated service/business-rule unit tests.
- Five API/security tests using the real security filter chain.
- A gated real-MySQL commit/rollback test pair.
- Eight browser acceptance scenarios and a defect repair.
- A test matrix, report, lecture, and evidence map.

## Safe configuration

Set only disposable local variables:

```powershell
$env:W16_MYSQL_URL = "jdbc:mysql://localhost:3307/webdev2_week16_test"
$env:W16_MYSQL_USERNAME = "webdev2_week16_test"
$env:W16_MYSQL_PASSWORD = (Read-Host "Disposable Week 16 DB password" -AsSecureString |
    ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
./mvnw.cmd test
```

Do not point the test at a personal or production database. The test URL must contain `week16`; execute [database/week16-mysql.sql](../../database/week16-mysql.sql) only by a DBA on the disposable database.
