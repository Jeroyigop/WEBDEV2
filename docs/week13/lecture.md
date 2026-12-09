# Week 13 — F1: Connect the Vanilla JS Frontend

## Baseline audit

The `week13` branch was created from the up-to-date `week11` branch at commit `1d001a7` (`Remove obsolete Week 11 report files`). The existing application is a Spring Boot REST API for pets; this milestone adds a browser read interface without replacing the API or entity model.

The API is layered as `PetController → PetService → PetRepository → Pet`. The service maps entities to `PetResponse` records, so database entities and lazy persistence details are not sent to browser code. The list endpoint returns Spring's paged response object; the pet records are in `content`, not at the top level.

```mermaid
flowchart LR
    Browser["Browser: index.html + app.js"]
    Controller["PetController"]
    Service["PetService"]
    Repository["PetRepository"]
    Database[("MySQL: pet")]
    Browser -->|"GET JSON /api/pets and /api/pets/{id}"| Controller
    Controller --> Service
    Service --> Repository
    Repository --> Database
    Controller -->|"Page<PetResponse> / PetResponse"| Browser
```

The branch baseline contains one principal resource and one domain table (`Pet`). The wider handbook minimum of two principal resources and three related domain tables is not met on `week11`; that is a project-scope gap to resolve in a later milestone, not something silently represented as complete here.

## Endpoint contract

All routes are rooted at `http://localhost:8080`. JSON errors use `ErrorResponse` with `status`, `message`, `timestamp`, and `errors` (an array of `{field,message}` for field errors, otherwise `null`).

| Method and path | Request | Success response | Relevant errors |
|---|---|---|---|
| `GET /api/pets` | Optional `page` (0), `size` (20, max 100), `sort` (default `id`, supported `id`, `microchipNumber`, `name`, `species`, `breed`), `direction` (`asc`/`desc`), `species` (case-insensitive exact filter) | `200`, Spring `Page<PetResponse>`; records are in `content`, including an empty array when no pets match | `400` for invalid page/size/sort/direction/parameter |
| `GET /api/pets/{id}` | Numeric pet ID | `200`, `PetResponse` | `400` invalid ID; `404` missing pet |
| `POST /api/pets` | `CreatePetRequest`: microchip number, name, species, breed | `201`, `PetResponse` and `Location` header | `400` validation; `409` duplicate microchip |
| `PUT /api/pets/{id}` | Complete `UpdatePetRequest` | `200`, `PetResponse` | `400` validation; `404` missing pet; `409` duplicate microchip |
| `PATCH /api/pets/{id}` | Partial `UpdatePetRequest` | `200`, `PetResponse` | `400` validation; `404` missing pet; `409` duplicate microchip |
| `DELETE /api/pets/{id}` | Numeric pet ID | `204`, no body | `400` invalid ID; `404` missing pet |

`PetResponse` is `{id, microchipNumber, name, species, breed}`. Validation errors are returned as `400` with `errors` entries containing the field name and message. Full endpoint examples and request constraints remain in [API.md](../../API.md).

## Browser, origin, and CORS boundaries

Spring serves the static frontend at `/` from `src/main/resources/static/`. The page uses its current HTTP origin as the API base by default and sends same-origin `GET` requests. On `http://localhost:8080`, the browser and API share an origin, so CORS is not involved. A separate frontend origin must set the public `api-base` meta value in `index.html` and be explicitly allowed by `WebConfig`; the existing CORS allow-list is `http://localhost:3000`. CORS is not authentication. No credentials or database connection information are placed in browser-delivered files.

The UI validates the paged `content` shape, creates elements with DOM APIs, and places API-provided values with `textContent`. It shows loading, empty, request-failure, and not-found messages. A user can select a listed pet or enter an ID to request its detail.

## Network diagnosis and evidence limits

In the temporary browser smoke test, the browser's resource record showed `GET /api/pets?page=0&size=10&sort=name%2Casc` → `200` and `GET /api/pets/1` → `200`; the detail DTO and UI both identified Clover (pet ID `1`, microchip `W13-QA-001`). Filtering for `Unicorn` returned `200` with an empty `content` array and the UI displayed “No pets found.” Looking up ID `999999` produced a `404`; this is expected because the record does not exist. The error body/UI state is not a successful detail response: the UI displays “Pet not found.” An intentionally intercepted `503` was used to verify that list failures display the API message. Network observations are summarized in [evidence/](./evidence/). All smoke data was fabricated in an ephemeral H2 database and is not MySQL submission evidence.

The MySQL service (`MySQL80`) is running and port `3307` accepts connections. The installed MySQL client is `8.0.46`; the exact server version could not be queried because the local `MYSQL_PASSWORD` environment variable is unset. A no-password read-only connection check was rejected with MySQL error `1045` (`Access denied for user 'root'@'localhost'`). Consequently, no claim is made that the browser has been verified against MySQL, and no SQL/API/UI row comparison or MySQL browser screenshot is included yet. Set the password locally as described in [checkpoint.md](./checkpoint.md), then collect that evidence without putting the password in Git or the browser.
