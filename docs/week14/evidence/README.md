# Week 14 evidence

No screenshots are included. The Week 14 UI/API was exercised using fabricated data in an isolated H2 database. This text records observed and automated results without presenting them as MySQL proof.

## Automated integration test result

Command:

```powershell
.\mvnw.cmd '-Dtest=PetRestApiIntegrationTests,Week14ApiIntegrationTests' test
```

Result: **9 tests, 0 failures, 0 errors** (6 Week 13 regression tests and 3 Week 14 integration tests). Database: H2 (`week14-pet-clinic` for the Week 14 test class).

| Case | Request/operation | Observed result |
|---|---|---|
| Pet create | `POST /api/pets` with valid pet | `201 Created`, response and `Location` returned |
| Pet update/read | `PUT /api/pets/{id}`, then `GET` | `200 OK`, updated fields persisted and returned |
| Pet delete | `DELETE /api/pets/{id}` without history | `204 No Content`; subsequent lookup is `404` |
| Owner create/list/update | `POST`, `GET /api/owners`, `PUT` | `201`, `200`, and `200`; current values returned |
| Invalid owner | Empty name and malformed email | `400 Bad Request` with field errors |
| Missing owner | `GET /api/owners/99999` | `404 Not Found` |
| Owner delete | Delete owner without visit history | `204 No Content` |
| Relationship options | Pet and owner list responses | `200`; each exposes persisted numeric `id` values |
| Visit create | `POST /api/visits` with selected pet and owner IDs | `201 Created`; response links both selected IDs |
| History protection | Delete pet and owner referenced by visit | Both return `409 Conflict`; history remains |
| Intake success | `POST /api/pet-intakes` with unique pet/owner and first visit | `201 Created`; response contains all 3 records; repository counts are 1 each |
| Intake rollback | New pet plus duplicate owner email | `409 Conflict`; failed pet absent; owner and visit counts unchanged |

## Browser observations (temporary H2 server)

The app was started on `http://localhost:8080/` with an ephemeral H2 database and served the current static UI over HTTP.

- Initial page displayed empty pet, owner, and visit states.
- Created pet `W14-BROWSER-001` through the form (`POST /api/pets`, `201`) and updated its name through Edit (`PUT /api/pets/1`, `200`).
- Created owner `browser-mika@example.test` (`POST /api/owners`, `201`); the visit selectors then included the actual pet and owner records from the API.
- Recorded a visit using those dropdown choices (`POST /api/visits`, `201`); the persisted visit appeared in the refreshed list.
- Confirmed and attempted to delete the pet with visit history (`DELETE /api/pets/1`, `409`); UI displayed “Pet has visit history and cannot be deleted.”
- In a clean H2 browser run, confirmed deletion of an unused pet (`204` with “Pet #1 deleted.”), edited an owner (`PUT`, `200`), and confirmed deletion of an unused owner (`204` with “Owner #2 deleted.”).
- Submitted new-patient intake (`POST /api/pet-intakes`, `201`); UI reported pet, owner, and visit IDs, and the refreshed lists showed the three records.
- Submitted a second intake with the existing owner email (`409`); the form kept the failed input, showed the conflict, and the rolled-back pet did not appear in the reloaded list.
- Stopped the temporary server and used Refresh; the browser observed `ERR_CONNECTION_REFUSED`, showed “Cannot reach the API. Check the application and try again.”, and cleared `aria-busy` to `false`.

The browser runs used no screenshots and did not connect to MySQL. The stopped-backend recovery behavior was verified, but a MySQL-backed SQL comparison remains outstanding.

## Browser request/response trace

These are actual browser requests captured during UI actions against the temporary H2 server. Payloads contain only fabricated values.

| Method/path | Request JSON | Response |
|---|---|---|
| `POST /api/pets` | `{"microchipNumber":"W14-NET-DELETE-001","name":"Network Pet","species":"Cat","breed":"Domestic"}` | `201 Created` |
| `PUT /api/pets/1` | `{"microchipNumber":"W14-NET-DELETE-001","name":"Network Pet Updated","species":"Cat","breed":"Domestic"}` | `200 OK` |
| `DELETE /api/pets/1` | Empty | `204 No Content` |
| `POST /api/owners` | `{"fullName":"Network Owner","email":"network-owner@example.test","phone":null}` | `201 Created` |
| `PUT /api/owners/1` | `{"fullName":"Network Owner Updated","email":"network-owner@example.test","phone":null}` | `200 OK` |
| `DELETE /api/owners/1` | Empty | `204 No Content` |

Intake success and duplicate-owner failure were separately exercised in the browser (`201` and `409`); the integration test verifies the failed transaction leaves no pet or visit. No screenshot was created; MySQL/SQL verification remains pending.

## MySQL verification query

Use the read-only [mysql-verification.sql](./mysql-verification.sql) against the disposable `week14_lab` database after running the approved INFOMAN1 setup and application workflow. Replace the sample markers with the exact fabricated markers submitted through the application. Do not use production or real personal data. Record actual SQL rows/results separately only after executing the queries.
