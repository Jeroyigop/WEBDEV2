# Week 18 Lecture — Architecture, Security, Transaction, Testing, Individual Defense

## 1. Full-Stack Architecture & Contract Defense (25 pts)

### Request Trace: `GET /api/pets?page=0&size=10`

| Layer | File | Responsibility |
|-------|------|----------------|
| **Vanilla JS** | `static/js/pet-list.js` → `fetch('/api/pets?page=0&size=10', {credentials: 'include'})` | Browser UI, pagination controls, CSRF header injection from meta tag |
| **Controller** | `PetController.java:32` → `@GetMapping` returns `Page<PetDTO>` | HTTP mapping, delegates to service, no business logic |
| **DTO** | `PetDTO.java` | Serialization contract: `id, name, species, breed, ownerId, ownerName` — no JPA entities exposed |
| **Service** | `PetService.java:45` → `petRepository.findAll(pageable).map(mapper::toDTO)` | Pagination, mapping, `@Transactional(readOnly=true)` |
| **Repository** | `PetRepository.java` extends `JpaRepository<Pet, Long>` | `findAll(Pageable)` → SQL `SELECT ... LIMIT ? OFFSET ?` |
| **JPA/MySQL** | `Pet` entity, `pet` table | Persistence; `owner_id` FK to `pet_owner` |

**Validation & Error Handling**: `@Valid` on DTOs in `POST/PUT` → `MethodArgumentNotValidException` → `GlobalExceptionHandler.java:28` → structured `ErrorResponse` (timestamp, status, error, message, path). Semantic codes: 400 validation, 401 unauthenticated, 403 forbidden, 404 missing, 409 conflict, 500 server.

---

## 2. Authentication / Authorization / Security Reasoning (25 pts)

| Concern | Implementation | File |
|---------|---------------|------|
| **Password hashing** | BCrypt (cost 10) via `PasswordEncoder` bean | `SecurityConfig.java:42` |
| **Login / logout** | Session-based, `POST /api/login`, `POST /api/logout`; `JSESSIONID` cookie `HttpOnly; Secure; SameSite=Strict` | `AuthController.java`, `SecurityConfig.java:58` |
| **Roles** | `ROLE_READER`, `ROLE_MANAGER` stored in `app_user.roles`; `UserDetailsService` loads authorities | `AppUserDetailsService.java` |
| **Backend-enforced checks** | `@PreAuthorize("hasRole('MANAGER')")` on mutating endpoints; ownership check in `PetService.delete` | `PetController.java`, `PetService.java:78` |
| **CSRF** | `CsrfTokenRepository` with cookie `XSRF-TOKEN`; `CsrfFilter` validates `X-XSRF-TOKEN` header on state-changing requests | `SecurityConfig.java:65`, `CsrfCookieFilter.java` |
| **Database identity** | Runtime MySQL user `webdev2_week17_app` — only `SELECT, INSERT, UPDATE, DELETE`; no DDL | `setup.md`, `week17-mysql.sql` |

**Distinctions**: Passwords never logged; session ID not in URL; CSRF token double-submit via cookie+header; DBA installs schema, runtime account cannot alter tables.

---

## 3. Business Rules & Transaction Explanation (20 pts)

### Multi-Record Atomic Workflow: New Patient Intake

**Endpoint**: `POST /api/intake` (DTO: `ownerName, ownerEmail, ownerPhone, petName, species, breed, visitDate, visitNotes`)

**Invariant**: Owner, Pet, and VetVisit must all succeed or all roll back — no orphan pet or visit.

**Service boundary**: `IntakeService.createIntake()` annotated `@Transactional` (default `REQUIRED`, `ISOLATION_READ_COMMITTED`).

```java
@Transactional
public IntakeResultDTO createIntake(IntakeRequestDTO req) {
    Owner owner = ownerRepository.save(new Owner(req.ownerName, req.ownerEmail, req.ownerPhone));
    Pet pet = petRepository.save(new Pet(req.petName, req.species, req.breed, owner));
    VetVisit visit = visitRepository.save(new VetVisit(req.visitDate, req.visitNotes, pet, owner));
    return mapper.toDTO(owner, pet, visit);
}
```

**Failure path test**: Force `visitRepository.save` to throw (e.g., unique constraint on visit date+pet). Verify via H2 console / MySQL `SELECT` — zero rows in `pet_owner`, `pet`, `vet_visit`.

**Concurrency**: `READ_COMMITTED` prevents dirty reads; `@Version` on `Pet` and `Owner` for optimistic locking on updates; intake is insert-only so no lost-update risk.

---

## 4. Testing, Debugging & Release Rationale (20 pts)

### Automated Tests (28 pass, 2 skipped MySQL)

| Suite | Coverage |
|-------|----------|
| `PetRestApiIntegrationTests` (6) | CRUD, pagination, validation, 404, DTO contract |
| `PetServiceUnitTests` (3) | Service logic, mapping, transaction rollback on exception |
| `SecurityIntegrationTests` (9) | Login, logout, roles, CSRF, ownership, session expiry |
| `Week14ApiIntegrationTests` (3) | API contracts, duplicate email 409, FK delete 409 |
| `Week16ApiSecurityTests` (5) | CSRF enforcement, reader vs manager, session handling |
| `Week16MySqlTransactionTests` (2 skipped) | Require disposable MySQL credentials |

### Fixed Defect Example

**Issue**: `Week14ApiIntegrationTests` — `DELETE /api/owners/{id}` returned 500 when owner had visits (FK violation).
**Root cause**: Service caught `DataIntegrityViolationException` but rethrew as generic `RuntimeException` → 500.
**Fix**: `OwnerService.delete` catches `DataIntegrityViolationException`, throws custom `ConflictException` → `GlobalExceptionHandler` maps to 409 with message "Owner has associated visits". Verified by test `deleteOwnerWithVisits_returns409`.

### Reproducible Deployment

- Maven wrapper builds `target/webdev2-0.0.1-SNAPSHOT.jar` (`./mvnw.cmd clean verify`)
- H2 rehearsal: set `SPRING_DATASOURCE_URL=jdbc:h2:file:...`, `DDL_AUTO=update` → stop/restart verifies persistence
- MySQL release: DBA runs `database/week17-mysql.sql`; runtime account env vars only
- Env var names (values never committed): `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD`, `APP_READER_USERNAME`, `APP_READER_PASSWORD`, `APP_MANAGER_USERNAME`, `APP_MANAGER_PASSWORD`, `SESSION_COOKIE_SECURE`, `SERVER_FORWARD_HEADERS_STRATEGY`, `APP_CORS_ALLOWED_ORIGIN`

---

## 5. Individual Technical Communication (10 pts)

### My Contribution

- Designed and implemented the full vanilla JS frontend (ES modules, fetch with credentials, CSRF header injection, pagination, error/loading/empty states)
- Built Spring Boot REST layer: controllers, DTOs, mappers, validation, `GlobalExceptionHandler`
- Implemented security: BCrypt encoding, session login/logout, role-based `@PreAuthorize`, ownership checks, CSRF double-submit cookie pattern
- Created multi-record `@Transactional` intake workflow with verified rollback
- Wrote 28 automated tests (integration + unit + security)
- Produced MySQL schema/seed/migration scripts, Maven wrapper, packaged JAR, all documentation

### Design Tradeoff

**Chose session-based auth + CSRF cookie over JWT** because:
- Simpler revocation (server-side session invalidation on logout)
- Native browser cookie handling with `HttpOnly; Secure; SameSite=Strict`
- CSRF protection built into Spring Security filter chain
- Tradeoff: requires sticky sessions / shared session store for horizontal scaling; accepted for this scope.

### Root-Cause Diagnosis

**Symptom**: Intermittent 403 on valid POST after login in integration tests.
**Investigation**: Test used `MockMvc` without `SecurityMockMvcConfigurers.springSecurity()`; session not propagated between requests.
**Fix**: Added `.apply(springSecurity())` to `MockMvcBuilders`; session cookie now persists across test requests. Confirmed all security tests pass deterministically.

### Known Limitations

1. H2 `MODE=MySQL` rehearsal does not guarantee MySQL-specific behavior (e.g., `ON DUPLICATE KEY`, fulltext indexes).
2. No horizontal scaling support — session stored in memory; would need Spring Session + Redis for production.
3. No API versioning strategy — breaking changes would require new endpoints.
4. Frontend served same-origin; separate frontend would require CORS + CSRF `CookieCsrfTokenRepository` with `SameSite=None; Secure`.
5. MySQL transaction tests skipped in CI without disposable DB; manual verification required.