# Week 13 Evidence

## Current smoke-test evidence

The browser list, detail, empty-filter, missing-ID, and simulated API-failure states were exercised against a temporary H2-backed Spring Boot process using fabricated `W13-QA-*` records. Browser resource records showed list `GET` → `200`, detail `GET /api/pets/1` → `200`, empty species filter → `200`, and missing ID `GET /api/pets/999999` → `404`. The interface displayed “Pet not found.” A browser-intercepted `503` displayed the API error message. These are UI/API smoke checks only, not MySQL evidence.

H2-only UI captures:

- `browser-list-h2-smoke.png`
- `browser-detail-h2-smoke.png`
- `browser-empty-h2-smoke.png`
- `browser-not-found-h2-smoke.png`
- `browser-api-failure-h2-smoke.png` (the `503` was intentionally intercepted in the browser)
- [browser-network-h2-smoke.md](./browser-network-h2-smoke.md) records request URLs, statuses, and the matching API/UI values.

## MySQL evidence still required

The local MySQL service is listening on port `3307`, but the `MYSQL_PASSWORD` environment variable is not configured in this session. A no-password connection check was denied. After setting the password locally:

1. Start the app with `.\mvnw.cmd spring-boot:run`.
2. In the browser, capture the list, a selected detail, an empty species filter, and a missing-ID state.
3. In DevTools Network, record the request URL, status, response headers, and JSON for the list and selected detail.
4. Run a read-only query against the same configured database and compare its row to the API DTO and browser display:

   ```sql
   SELECT id, microchip_number, name, species, breed
   FROM pet
   WHERE id = <the selected pet id>;
   ```

5. Save redacted captures and query results in this folder. Never include the MySQL password or private data.

No MySQL captures are checked in because they could not be collected or truthfully verified in this environment.
