# Week 14 — F2: Full Browser CRUD and Business Workflow

## Baseline and domain continuity

This milestone continues the Pet Registry interface and API from `week13`. The corresponding INFOMAN1 domain is the clinic schema: `pet`, `pet_owner`, and `vet_visit`. `Pet` and `PetOwner` are the two principal CRUD resources; visits preserve the relationship and history between them. The implementation uses the same table and column names as INFOMAN1 Week 13 and the intake workflow documented in INFOMAN1 Week 14.

The browser is served by Spring Boot. It submits JSON to controllers, which call services and Spring Data repositories. Only response DTOs leave the service boundary; entities and lazy relationships are not serialized. MySQL remains the intended persistent database. Automated tests and the local browser walkthrough in this workspace used isolated H2, so those results are not presented as MySQL evidence.

```mermaid
flowchart LR
    Browser["Vanilla JS forms and lists"]
    PetController["PetController"]
    OwnerController["PetOwnerController"]
    VisitController["VetVisitController"]
    IntakeController["PetIntakeController"]
    PetService["PetService"]
    OwnerService["PetOwnerService"]
    VisitService["VetVisitService"]
    IntakeService["PetIntakeService @Transactional"]
    PetRepo["PetRepository"]
    OwnerRepo["PetOwnerRepository"]
    VisitRepo["VetVisitRepository"]
    DB[("MySQL: pet, pet_owner, vet_visit")]
    Browser -->|"JSON CRUD /api/pets"| PetController --> PetService --> PetRepo
    Browser -->|"JSON CRUD /api/owners"| OwnerController --> OwnerService --> OwnerRepo
    Browser -->|"IDs from API selectors"| VisitController --> VisitService
    VisitService --> PetRepo
    VisitService --> OwnerRepo
    VisitService --> VisitRepo
    Browser -->|"one POST /api/pet-intakes"| IntakeController --> IntakeService
    IntakeService --> PetRepo
    IntakeService --> OwnerRepo
    IntakeService --> VisitRepo
    PetRepo --> DB
    OwnerRepo --> DB
    VisitRepo --> DB
```

## Endpoint contract

All success responses use DTOs. Error responses retain the existing `ErrorResponse` shape: `status`, safe `message`, `timestamp`, and either `errors` (field-level `{field,message}` entries) or `null`.

| Method/path | Request / relationship | Success | Errors and behavior |
|---|---|---|---|
| `GET /api/pets?page=&size=&sort=&direction=&species=` | Optional page, sort and exact species filter | `200`, `Page<PetResponse>` with records in `content` | `400` invalid paging/filter/sort |
| `GET /api/pets/{id}` | Numeric ID | `200 PetResponse` | `400` invalid ID; `404` absent |
| `POST /api/pets` | Complete create DTO; no generated ID | `201 PetResponse` plus `Location` | `400` field errors; `409` duplicate microchip |
| `PUT /api/pets/{id}` | Complete editable representation | `200 PetResponse` | `400`, `404`, `409` |
| `PATCH /api/pets/{id}` | Only supplied editable fields | `200 PetResponse` | `400`, `404`, `409` |
| `DELETE /api/pets/{id}` | Numeric ID | `204`, empty body | `404` absent; `409` visit history prevents deletion |
| `GET /api/owners?page=&size=` | Paginated owner listing | `200`, `Page<OwnerResponse>` with `content` | `400` invalid paging |
| `GET /api/owners/{id}` | Numeric ID | `200 OwnerResponse` | `400`, `404` |
| `POST /api/owners` | Full name, email, optional phone | `201 OwnerResponse` plus `Location` | `400` field errors; `409` duplicate email |
| `PUT /api/owners/{id}` | Complete editable representation | `200 OwnerResponse` | `400`, `404`, `409` duplicate email |
| `DELETE /api/owners/{id}` | Numeric ID | `204`, empty body | `404` absent; `409` visit history prevents deletion |
| `GET /api/visits?page=&size=` | Related pet/owner display values are DTO fields | `200`, paginated `VetVisitResponse` | `400` invalid paging |
| `POST /api/visits` | `petId`, `ownerId`, ISO local `visitAt`, type, optional notes, nonnegative fee | `201 VetVisitResponse` | `400` invalid input; `404` missing referenced pet/owner |
| `POST /api/pet-intakes` | Nested new pet and new owner plus first visit data | `201 PetIntakeResponse` with `pet`, `owner`, and `visit` | `400` field errors; `409` duplicate microchip/email and full transaction rollback |

The relationship selectors fetch current pet and owner pages from the API and submit their numeric IDs. They never submit display text or trust a hard-coded foreign key. Full request fields, pagination behavior, and error shapes are specified in [API.md](../../API.md).

## Forms, methods, and validation boundaries

The edit controls populate all persisted values and use `PUT` with the complete editable representation. The browser does not confuse replacement with the existing pet `PATCH`, which sends only supplied fields. Create payloads contain editable fields only; generated IDs stay server-owned. Cancel resets edit state without sending a request. Network and API failures leave user-entered values available for correction.

HTML required/type/length constraints provide immediate usability feedback. DTO Bean Validation is authoritative for request shape, required values, lengths, email format, and fee bounds. MySQL unique indexes and foreign keys remain authoritative for concurrent duplicate values and referential integrity. The `ResourceConflictException` mapping returns safe `409` messages rather than SQL or stack-trace details.

Mutation buttons are disabled while their request is pending and restored in `finally`. A request helper handles JSON, text, and empty `204` bodies; it does not attempt `response.json()` for deletion. After success, the browser reloads persisted lists. A page that becomes invalid after deleting its last row is moved to the last available page. API values are put into DOM `textContent`; untrusted server HTML is not injected. Delete confirmation names the selected record.

## Delete policy and transactional invariant

Pets and owners with visit history are not deleted or cascaded. The service forces the database delete to flush; an FK rejection becomes `409 Conflict` with a history-specific message. A pet or owner with no visits can be deleted (`204`). The UI reports both outcomes and does not treat an unremoved row as success.

The approved workflow is the INFOMAN1 new-patient intake. Its invariant is: an intake is complete only if the new pet, new owner, and linked first visit all exist. `PetIntakeService.register` is one Spring-proxied `@Transactional` boundary. It flushes pet, owner, and visit inserts to surface a database constraint failure promptly, without committing between writes. A duplicate owner email after the pet flush raises a runtime conflict; the exception exits the service and Spring rolls back the pet as well. The service never catches a failure and returns a success-shaped response.

The pet microchip and owner email unique indexes are the concurrency controls for duplicate registrations. Application pre-checks alone would race, so database uniqueness remains the final arbiter. The intake has no client-supplied role, trusted total, or existing record ID.

## Executed diagnosis and remaining evidence

The targeted Maven suite passed **9 tests**: six Week 13 regressions and three Week 14 API integration tests. The Week 14 tests exercised pet and owner CRUD, invalid input (`400`), missing resources (`404`), successful deletes (`204`), relationship selection, FK conflicts (`409`), intake success (`201`), and duplicate-email rollback (`409` with no partial pet or visit). They ran against isolated H2.

A temporary H2-backed browser run also confirmed the empty-list state, pet create (`201`), edit (`PUT 200`) and unused-record delete (`204`), owner create (`201`), edit (`PUT 200`) and unused-record delete (`204`), API-populated pet/owner selection, visit create (`201`), history-protected delete (`409`), intake success (`201`), and duplicate-owner intake failure (`409`). Actual browser request/response records with methods, mutation payloads, and codes are listed in [evidence/README.md](./evidence/README.md); the failed intake form retained its values and the rolled-back pet did not appear in the reloaded list. After stopping the server, Refresh surfaced `ERR_CONNECTION_REFUSED`, displayed a recoverable connection message, and cleared the list's busy state. These results validate application/UI behavior, not MySQL storage.

Live MySQL verification and DevTools/SQL comparison have not been completed in this environment. See the [checkpoint](./checkpoint.md) and [evidence notes](./evidence/README.md); do not claim H2 data as MySQL evidence.
