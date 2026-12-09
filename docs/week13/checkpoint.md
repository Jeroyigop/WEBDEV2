# Week 13 — F1 Checkpoint

## Scope and status

Branch: `week13`, based on `week11` commit `1d001a7`.

This checkpoint adds a vanilla JavaScript read-only browser UI to the existing Pet REST API. The prior uncommitted Week 14 work was preserved in a Git stash before branching and is not included in this checkpoint.

## Setup and run

Requirements recorded from this workspace:

- Spring Boot `4.1.1`
- Maven Wrapper using Maven `3.9.16`
- Java compiler target `17`; local runtime used for validation: Java `21.0.8`
- MySQL service `MySQL80`, configured by this project for `localhost:3307`; installed client `8.0.46`
- Exact MySQL server version remains unverified because authentication was unavailable

Set the MySQL password in the same PowerShell session used to launch the application. Do not put the value in Git, a browser setting, or this document:

```powershell
$env:MYSQL_PASSWORD = "<set your local MySQL password>"
.\mvnw.cmd spring-boot:run
```

The database name defaults to `webdev2_lab7`; override it locally with `MYSQL_DATABASE` if needed. Hibernate is configured to update the schema rather than drop and recreate it on every startup. Browse to `http://localhost:8080/`; the API remains at `/api/pets`.

Run the API and static-resource tests with:

```powershell
.\mvnw.cmd -Dtest=PetRestApiIntegrationTests test
```

These automated tests use an isolated H2 database. They do not replace the required MySQL validation. Do not treat the H2 smoke records as project data.

## Requirement → feature → test/evidence map

| Requirement | Feature/file | Test or evidence | Status |
|---|---|---|---|
| List pets from the existing API | `static/app.js`, `loadPets()` | `PetRestApiIntegrationTests` exercises the paged API; temporary H2 browser smoke rendered three fabricated records | Implemented; MySQL verification pending |
| Read records from `Page.content` | `static/app.js`, response-shape guard | Existing API tests assert `$.content` is an array; browser smoke rendered the content records | Implemented |
| Load a selected pet by ID | `static/app.js`, `loadPet()` | Existing API CRUD test covers detail response; browser smoke rendered Clover's detail DTO | Implemented |
| Display empty, loading, failure, and missing-record states | `static/index.html`, `static/app.js` | H2 filter returned an empty page; browser showed “No pets found.”; ID `999999` returned 404; intercepted 503 displayed its message | Implemented; browser smoke only |
| Render user-provided values safely | `static/app.js`, element creation and `textContent` | Code inspection; no HTML interpolation is used | Implemented |
| Serve frontend through HTTP beside the API | Spring static resources | `servesTheVanillaJavascriptReadInterfaceFromTheSameOrigin` checks `/`, `/index.html`, `/app.js`, and `/styles.css` | Automated test passed |
| Compare browser/API row with MySQL `SELECT` | MySQL-backed API and SQL | Pending local MySQL authentication; see [evidence README](./evidence/README.md) | Blocked |

## API, origin, and configuration notes

- `GET /api/pets?page=0&size=10&sort=name%2Casc` returns a `Page<PetResponse>`; the browser reads its `content` array.
- `GET /api/pets/{id}` returns the selected `PetResponse`; a missing ID returns the structured `404` `ErrorResponse`.
- The UI uses the same HTTP origin as Spring by default. Same-origin requests do not require CORS.
- `WebConfig` retains its existing `http://localhost:3000` allow-list for a separate local frontend. If a different origin is used, configure that exact origin and the API base; do not use `no-cors`.
- The browser receives no MySQL credentials. `MYSQL_PASSWORD` is server-side environment configuration.

## Current defects and follow-up

1. The workspace MySQL service is reachable, but this session has no configured `MYSQL_PASSWORD`; login was denied. Real MySQL startup, Network/API/SQL comparison, and MySQL-backed screenshots remain outstanding.
2. The `week11` foundation has one principal resource and one domain table. It does not yet satisfy the handbook's overall two-resource/three-related-domain-table minimum. Do not claim that broader scope is complete.
3. The H2 browser smoke used only fabricated temporary records. These records are not persisted and are not evidence of MySQL integration.

## Change log

- Added a Spring-served responsive vanilla HTML/CSS/JavaScript pet list and detail interface.
- Added species filtering, page navigation, ID lookup, and visible loading/empty/error/not-found states.
- Used DOM construction and `textContent` for response values.
- Changed Hibernate startup from `create-drop` to `update` so an application restart does not drop existing MySQL tables/data.
- Added a static-resource integration test and updated the API guide with the browser entry point.
- Preserved the pre-existing uncommitted work in a stash; it was not discarded or included here.
