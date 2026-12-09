# Week 16 Full Step Guide

This guide walks through the Week 16 checks and the evidence screenshots shown in the supplied reference. This branch's application is **Pet Registry**: the reference's “product” checks map to pet CRUD, and “order transaction” maps to the atomic new-patient intake workflow.

## 1. Prepare and run the automated tests

1. Use a JDK compatible with the project's Java 17 target.
2. Open PowerShell at the repository root.
3. Run the full test suite:

   ```powershell
   .\mvnw.cmd clean test
   ```

4. Confirm `BUILD SUCCESS`. Two MySQL transaction tests are expected to be skipped unless the optional disposable MySQL setup in section 9 is configured.

## 2. Start an isolated local application

Use the included H2 database for browser acceptance. This creates a separate local test database and does not connect to MySQL. Set fictional local account names and passwords; passwords must be at least 12 characters. Do not put credentials in source files or screenshots.

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:h2:file:./target/week16-local;MODE=MySQL;DB_CLOSE_ON_EXIT=FALSE"
$env:SPRING_DATASOURCE_USERNAME = "sa"
$env:SPRING_DATASOURCE_PASSWORD = ""
$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME = "org.h2.Driver"
$env:SPRING_JPA_DATABASE_PLATFORM = "org.hibernate.dialect.H2Dialect"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "update"
$env:APP_READER_USERNAME = "week16-reader"
$env:APP_READER_PASSWORD = (Read-Host "Enter a local reader password (12+ characters)" -AsSecureString |
  ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
$env:APP_MANAGER_USERNAME = "week16-manager"
$env:APP_MANAGER_PASSWORD = (Read-Host "Enter a local manager password (12+ characters)" -AsSecureString |
  ForEach-Object { [System.Net.NetworkCredential]::new("", $_).Password })
$env:SESSION_COOKIE_SECURE = "false"
.\mvnw.cmd spring-boot:run
```

Keep this PowerShell window open while testing. Open `http://localhost:8080/` and confirm the sign-in page loads. Optionally open `http://localhost:8080/api/health` and confirm it returns HTTP 200. This H2 run is local test evidence, not proof of MySQL behavior.

The local account bootstrap does not replace passwords for accounts that already exist in this database. Reuse the same account passwords on later runs, or choose a fresh disposable H2 database path and usernames.

If startup reports `Wrong user name or password` for H2, the database file at this path was created earlier with different database credentials. Do not delete it to recover; change the filename in `SPRING_DATASOURCE_URL` (for example, to `./target/week16-local-fresh`) and start again to create a new disposable database.

## 3. Sign in as manager and prepare test records

1. Sign in with the local manager account configured above.
2. Confirm the page identifies the session as `MANAGER` and shows the manager forms.
3. For the pagination check, make sure there are at least 11 pets. The list shows 10 per page. If the test database is empty, create 11 or more pets with distinct microchip numbers, for example `W16-CHIP-001`, `W16-CHIP-002`, and so on.
4. Use a mix of species (for example, `Cat` and `Dog`) so the filter can be checked.
5. Use records with visit history for the delete-conflict test. The intake in section 8 creates one such pet.

## 4. Capture manager login and session

1. Sign out if a session is already active.
2. Sign in again as the manager.
3. Wait for the pet, owner, and visit sections to load.
4. Capture the signed-in identity and visible manager workspace as `uat-01-manager-login-session.png`.
5. Keep the password field out of the screenshot. Never capture cookies, CSRF tokens, or browser storage.

## 5. Capture filter and pagination

1. Clear the species filter and confirm the list has at least two pages.
2. Select **Next** and confirm the page indicator advances; select **Previous** and confirm it returns.
3. Enter a species such as `Cat` and apply the filter.
4. Confirm only matching pets appear. Clear the filter and confirm the unfiltered list returns.
5. Capture the filter and page controls/results as `uat-02-filter-pagination.png`.

## 6. Create and update a pet

### Create

1. In **Add a pet**, enter a unique microchip number, name, species, and breed.
2. Select **Create pet**.
3. Confirm the success status and that the pet appears in the list.
4. Capture the completed result as `uat-03-create-product.png` (the reference filename says “product”; this branch creates a pet).

### Update

1. Select **Edit** beside a pet.
2. Change its name or breed and select **Save pet**.
3. Confirm the updated value appears in the list or detail view.
4. Capture the result as `uat-04-update-product.png`.

## 7. Check delete conflict, successful delete, and validation

### Delete conflict

1. First complete the successful intake in section 8, then return here and use the pet it created; that pet has a visit attached.
2. Select **Delete**, then confirm in the in-page dialog.
3. Confirm the application reports a conflict and the pet remains in the list. Visit history must not be deleted with the pet.
4. Capture the conflict and retained pet as `uat-05-delete-conflict.png`.

### Successful delete

1. Create a separate pet that has no visit history.
2. Select **Delete** and confirm in the dialog.
3. Confirm the success status and that the pet is removed from the list.
4. Capture the result as `uat-05-delete-success.png`.

### Validation error

1. In **Add a pet**, enter whitespace for a required field such as the pet name, and enter valid values for the other fields.
2. Submit the form. Browser-required validation may block a truly empty field; whitespace passes that check and should be rejected by server validation.
3. Confirm an error is shown and the invalid record was not added.
4. Capture the validation message as `uat-06-validation-error.png`.

## 8. Check reader access and atomic intake

### Reader read-only access

1. Sign out of the manager account.
2. Sign in with the configured reader account.
3. Confirm the role is `READER`, records can be listed and viewed, and manager-only create/edit/delete/intake controls are hidden.
4. Capture the read-only workspace as `uat-07-reader-readonly.png`.
5. Automated API tests separately verify that a reader's attempted mutation is denied with HTTP 403 when a valid CSRF token is present.

### Atomic new-patient intake

1. Sign out and sign back in as the manager.
2. Complete all three intake sections: pet, new owner, and first visit. Use a new microchip and email address.
3. Submit **Register intake atomically** once.
4. Confirm the success status and that the pet, owner, and visit are visible in their respective sections.
5. This pet is now suitable for the delete-conflict check in section 7.
6. Capture the successful transaction as `uat-08-order-transaction.png`. In this branch, the corresponding feature is **New-patient intake**, not an order.
7. Optional rollback check: submit another intake using a unique pet microchip but an email already used by an owner. Confirm the conflict is reported and the new pet does not appear; a failed intake must not leave partial records.

## 9. Check mobile layout and optional MySQL evidence

### Mobile layout and numeric keyboard

1. Open the application on a phone on the same trusted local network, or use browser device emulation to check a narrow viewport (about 375 pixels).
2. Sign in and verify the forms, lists, and dialog fit the screen without horizontal overflow.
3. Focus the numeric pet-ID field. On a physical phone, confirm the numeric keyboard is offered. Desktop emulation can verify the narrow layout and `inputmode` hint, but may not display a software keyboard.
4. Capture the mobile view as `uat-08-mobile-keyboard.png`.

### Optional real-MySQL transaction tests

Run this only if a DBA has prepared a **disposable** Week 16 MySQL database with the application's required tables and grants. Never use a personal or production database. The tracked `database/week16-mysql.sql` creates the test database/user and grants DML privileges; it does not create the application tables.

Set `W16_MYSQL_URL`, `W16_MYSQL_USERNAME`, and `W16_MYSQL_PASSWORD` locally, with the database name in the URL containing `week16`, then run:

```powershell
.\mvnw.cmd test
```

The tests use `ddl-auto=validate` and check both successful pet/owner/visit commit and rollback after a duplicate-owner conflict. If no disposable MySQL database is available, leave these tests skipped and report that limitation rather than claiming MySQL execution.

## Evidence checklist

| Screenshot name | Check |
|---|---|
| `uat-01-manager-login-session.png` | Manager login and active session |
| `uat-02-filter-pagination.png` | Species filter and multiple pages |
| `uat-03-create-product.png` | Pet created (reference filename retained) |
| `uat-04-update-product.png` | Pet updated (reference filename retained) |
| `uat-05-delete-conflict.png` | Referenced pet remains after conflict |
| `uat-05-delete-success.png` | Unreferenced pet deleted |
| `uat-06-validation-error.png` | Invalid field rejected |
| `uat-07-reader-readonly.png` | Reader can view but has no manager controls |
| `uat-08-mobile-keyboard.png` | Narrow layout and numeric input behavior |
| `uat-08-order-transaction.png` | Atomic new-patient intake (reference filename retained) |

Save screenshots only if the course submission requires them. Before sharing or committing any screenshot, check that it contains no passwords, session identifiers, CSRF tokens, or other private information. The current evidence README describes the repository's existing screenshot policy.

## 10. Stop the local run

1. Return to the PowerShell window running Spring Boot and press `Ctrl+C`.
2. Do not point the local profile at a shared or production database.
3. Keep the H2 database only as long as needed for this test run; if you later remove it, stop the application first and delete only the specific H2 files created for this guide.
