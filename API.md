# Pet REST API

## Release health

`GET /api/health` is public and returns `200` with a safe startup/dependency result:

```json
{"status":"UP","database":"database reachable"}
```

This is a database-backed smoke check, not a proof of every workflow. It does not expose credentials, SQL, versions, or exception details. For an unhealthy application or unreachable database, the request is not expected to complete or may return an unexpected-error response.

Base URL: `http://localhost:8080`
Resource: `/api/pets`

The API uses JSON. Pet responses expose `id`, `microchipNumber`, `name`, `species`, and `breed`; JPA entities are not returned directly. Error responses use this shape:

```json
{
  "status": 404,
  "message": "Pet with ID 0 was not found.",
  "timestamp": "2026-11-25T02:00:00Z",
  "errors": null
}
```

Validation errors include field-level details:

```json
{
  "status": 400,
  "message": "Request validation failed.",
  "timestamp": "2026-11-25T02:00:00Z",
  "errors": [
    { "field": "name", "message": "Pet name is required." }
  ]
}
```

## Endpoints

### List pets

`GET /api/pets`

Returns a page of pets; filtering by species is optional.

| Query parameter | Type | Default | Description |
|---|---|---|---|
| `page` | integer | `0` | Zero-based page number |
| `size` | integer | `20` | Page size, capped at `100` |
| `sort` | string | `id` | Sort field (`id`, `microchipNumber`, `name`, `species`, or `breed`); optionally use `field,direction`, e.g. `name,asc` |
| `direction` | string | `asc` | Sort direction (`asc` or `desc`) when not included in `sort` |
| `species` | string | none | Optional case-insensitive exact species filter |

Example: `GET /api/pets?page=0&size=5&sort=name,asc`

```json
{
  "content": [
    {
      "id": 1,
      "microchipNumber": "CHIP-001",
      "name": "Clover",
      "species": "Rabbit",
      "breed": "Holland Lop"
    }
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 5,
  "number": 0
}
```

Responses: `200 OK`; `400 Bad Request` for invalid page, size, sort, direction, or parameter type; `500 Internal Server Error` for unexpected errors.

### Get a pet

`GET /api/pets/{id}`

Returns the pet with the specified numeric ID. No request body.

Example response:

```json
{
  "id": 1,
  "microchipNumber": "CHIP-001",
  "name": "Clover",
  "species": "Rabbit",
  "breed": "Holland Lop"
}
```

Responses: `200 OK`; `404 Not Found` when the ID does not exist; `400 Bad Request` for an invalid ID; `500 Internal Server Error` for unexpected errors.

### Create a pet

`POST /api/pets`

Creates a pet and returns its resource URI in the `Location` header.

Request body (`Content-Type: application/json`):

| Field | Type | Required | Constraints |
|---|---|---|---|
| `microchipNumber` | string | Yes | Not blank; maximum 50 characters; unique |
| `name` | string | Yes | Not blank; maximum 100 characters |
| `species` | string | Yes | Not blank; maximum 80 characters |
| `breed` | string | Yes | Not blank; maximum 100 characters |

Example:

```json
{
  "microchipNumber": "CHIP-001",
  "name": "Clover",
  "species": "Rabbit",
  "breed": "Holland Lop"
}
```

Responses: `201 Created` with a `Location` header and `PetResponse` body; `400 Bad Request` with field validation details for invalid input; `409 Conflict` if the microchip number is already in use; `500 Internal Server Error` for unexpected errors.

### Replace a pet

`PUT /api/pets/{id}`

Replaces all editable pet fields; all four fields must be provided.

Request body uses the same fields and length limits as `POST`. Example:

```json
{
  "microchipNumber": "CHIP-001",
  "name": "Clover Updated",
  "species": "Rabbit",
  "breed": "Mini Lop"
}
```

Responses: `200 OK` with the updated `PetResponse`; `400 Bad Request` for missing, blank, oversized, or invalid fields; `404 Not Found` when the ID does not exist; `409 Conflict` if the microchip number belongs to another pet; `500 Internal Server Error` for unexpected errors.

### Partially update a pet

`PATCH /api/pets/{id}`

Updates only the supplied fields; omitted or `null` fields remain unchanged.

Request body: any subset of `microchipNumber`, `name`, `species`, and `breed`. Supplied strings must not be blank and must meet the same length limits as `POST`.

Example:

```json
{ "name": "Clover Patched" }
```

Responses: `200 OK` with the updated `PetResponse`; `400 Bad Request` for invalid fields; `404 Not Found` when the ID does not exist; `409 Conflict` if the microchip number belongs to another pet; `500 Internal Server Error` for unexpected errors.

### Delete a pet

`DELETE /api/pets/{id}`

Deletes the pet with the specified numeric ID. No request body.

Responses: `204 No Content` when deleted; `404 Not Found` when the ID does not exist; `409 Conflict` when visit history references the pet; `400 Bad Request` for an invalid ID; `500 Internal Server Error` for unexpected errors. Visit history is not cascade-deleted.

## Owners

Owner responses expose `id`, `fullName`, `email`, and `phone`; JPA entities are not serialized.

### List owners

`GET /api/owners?page=0&size=20`

Returns a Spring `Page<OwnerResponse>` with records in `content`. `page` is zero-based; `size` is at least 1 and capped at 100. Responses: `200 OK`, including an empty page; `400 Bad Request` for invalid pagination.

### Get an owner

`GET /api/owners/{id}`

Responses: `200 OK` with `OwnerResponse`; `400 Bad Request` for an invalid ID; `404 Not Found` for an absent owner.

### Create an owner

`POST /api/owners`

Request JSON:

```json
{
  "fullName": "Mika Santos",
  "email": "mika@example.test",
  "phone": "09170000001"
}
```

`fullName` is required (max 100 characters), `email` is required and valid (max 254 characters, unique), and `phone` is optional (max 30 characters). Responses: `201 Created` with an `OwnerResponse` and `Location`; `400 Bad Request` with field errors; `409 Conflict` for a duplicate email.

### Replace an owner

`PUT /api/owners/{id}`

Requires the complete editable representation: `fullName`, `email`, and `phone` (use `null` for no phone). Responses: `200 OK` with the updated `OwnerResponse`; `400 Bad Request`; `404 Not Found`; `409 Conflict` for an email already used by another owner.

### Delete an owner

`DELETE /api/owners/{id}`

Responses: `204 No Content` on deletion; `404 Not Found` if absent; `409 Conflict` when visit history references the owner. Visit history is not cascade-deleted.

## Vet visits and relationship selection

`GET /api/visits?page=0&size=20` returns a page of `VetVisitResponse` records. The response includes visit data and the `petId`, `petName`, `ownerId`, and `ownerName` related values. The browser obtains pet and owner options from the current `GET /api/pets` and `GET /api/owners` pages; it submits numeric IDs rather than display labels or hard-coded foreign keys.

`POST /api/visits` records a visit for an existing pet and owner:

```json
{
  "petId": 1,
  "ownerId": 1,
  "visitAt": "2026-12-08T10:00:00",
  "visitType": "Examination",
  "notes": "Routine check",
  "fee": 250.00
}
```

`visitAt` is an ISO local date-time, `visitType` is required (max 80 characters), `notes` is optional (max 500 characters), and `fee` is required and nonnegative (up to 6 integer and 2 fraction digits). Responses: `201 Created`; `400 Bad Request` with field errors; `404 Not Found` if either referenced record is absent.

## Atomic new-patient intake

`POST /api/pet-intakes` creates a pet, a new owner, and their first visit in a single service-level transaction:

```json
{
  "pet": {
    "microchipNumber": "W14-CHIP-001",
    "name": "Clover",
    "species": "Rabbit",
    "breed": "Holland Lop"
  },
  "owner": {
    "fullName": "Mika Santos",
    "email": "mika@example.test",
    "phone": "09170000001"
  },
  "visitAt": "2026-12-08T10:00:00",
  "visitType": "Initial examination",
  "notes": "New-patient intake",
  "fee": 250.00
}
```

Responses: `201 Created` with `PetIntakeResponse` containing `pet`, `owner`, and `visit`; `400 Bad Request` with validation errors; `409 Conflict` if the microchip or email already exists. Pet, owner, and visit inserts are flushed within `PetIntakeService.register`, which is `@Transactional`. A database constraint failure escapes as a conflict so Spring rolls back the complete operation; no partial intake is returned as success.

## Week 14 browser CRUD interface

The vanilla JavaScript frontend is served by Spring Boot at `http://localhost:8080/`. It supports pet and owner create/list/detail/update/delete, lists visits, and uses backend-loaded pet and owner selectors when recording a visit. `PUT` sends a complete editable representation; the existing Pet API `PATCH` changes only supplied fields. Deletes require browser confirmation, handle the API's `204` response without parsing JSON, and display `409` if visit history prevents removal. New-patient intake submits one request to `/api/pet-intakes`, not independent pet/owner/visit writes.

The browser uses the page's current origin as its API base by default. When the frontend and API are served from the same origin, CORS does not apply. Request failures preserve form contents; HTML error pages are not inserted into the DOM.

## Validation and CORS

Request DTOs use Bean Validation and controller request bodies are validated with `@Valid`. The global exception handler returns the same `ErrorResponse` structure for validation, not-found, conflict, malformed-body, and unexpected errors.

CORS applies to `/api/**`. It allows origin `http://localhost:3000`, credentials, all request headers, and `GET`, `HEAD`, `POST`, `PUT`, `PATCH`, `DELETE`, and `OPTIONS`. The Week 15 browser helper deliberately uses `credentials: "same-origin"`; run the authenticated UI at the API's origin. The CORS mapping is not proof that session cookies work from a separate frontend origin. Supporting one would require `credentials: "include"`, compatible cookie settings, and explicit cross-origin session/CSRF testing.

```powershell
curl.exe -i -X OPTIONS http://localhost:8080/api/pets -H "Origin: http://localhost:3000" -H "Access-Control-Request-Method: POST"
```

The response includes `Access-Control-Allow-Origin: http://localhost:3000`.

## Week 15 authentication and authorization

The browser uses Spring Security server-side sessions. The session cookie is `HttpOnly`, `SameSite=Lax`, and `Secure` when `SESSION_COOKIE_SECURE=true` (set this behind HTTPS). The browser sends same-origin requests and keeps the CSRF token in memory only; it does not store passwords, tokens, or session identifiers in local storage.

| Request | Access | Contract |
|---|---|---|
| `GET /api/csrf` | Public bootstrap | `200` JSON `{ "headerName": "X-CSRF-TOKEN", "token": "..." }`; creates/loads the session CSRF token |
| `POST /api/login` | Public, CSRF required | Form-urlencoded `username` and `password`; `200` JSON `{ "username": "...", "role": "READER\|MANAGER" }` or generic `401` JSON on invalid credentials |
| `GET /api/me` | Authenticated | `200` JSON `{ "username": "...", "role": "READER\|MANAGER" }`; anonymous requests receive structured `401` |
| `POST /api/logout` | Any authenticated role, CSRF required | `204 No Content`; invalidates the session |
| `GET /api/**` other than the public CSRF endpoint | `READER` or `MANAGER` | Existing read response; anonymous requests receive structured `401` |
| Mutating `/api/**` requests | `MANAGER` only, CSRF required | Existing create/update/delete/workflow response; insufficient role receives structured `403` |

For each login, first call `GET /api/csrf`, then submit `POST /api/login` with the returned header name and token. After login, fetch `/api/csrf` again and use the fresh token on every `POST`, `PUT`, `PATCH`, and `DELETE`, including logout. A `403` may indicate either a missing/invalid CSRF token or an authenticated role denial; verify role authorization with a valid token. An expired session returns JSON `401`, not an HTML redirect.

There is no public registration or client-selected role. Provision local fictional accounts by setting both `APP_READER_USERNAME`/`APP_READER_PASSWORD` and `APP_MANAGER_USERNAME`/`APP_MANAGER_PASSWORD` in the process environment. The startup bootstrap creates missing accounts with BCrypt hashes and fixed roles; it does not update an existing account's password. Passwords must be at least 12 characters. Do not put credentials in this collection, source control, or screenshots. See [docs/week15/checkpoint.md](docs/week15/checkpoint.md) for local setup and MySQL account privileges.
