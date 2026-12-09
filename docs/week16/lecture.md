# Week 16 Test Strategy

## Test layers

- **Service unit tests** isolate business decisions. `PetServiceUnitTests` mocks `PetRepository` and verifies duplicate microchip prevention, missing-ID behavior, and visit-history delete conflict translation. These tests prove decisions but cannot prove SQL constraints or transaction rollback.
- **API/security tests** use real Spring Security filters and MockMvc. `Week16ApiSecurityTests` verifies 401, reader 403, manager 201, Bean Validation 400, and missing resource 404 behavior with the real filter chain.
- **Database integration tests** use Spring Data/JPA and H2 or MySQL. The existing H2 suite proves mappings and application transaction behavior quickly but is not evidence for MySQL-specific constraints or permissions.
- **Browser acceptance** verifies complete user-visible workflows. It does not replace API or database assertions.

## Transaction and security validity

The MySQL transaction class calls the Spring-managed `PetIntakeService`, not a mocked service or repository. It does not add `@Transactional` to the test method, so the test does not wrap the production commit boundary in a test transaction. The rollback case forces an owner uniqueness conflict after the pet write and reads state through repository methods after the service call. The false-positive risk is treating a visible first write as a rollback when the test transaction or open persistence context hides an uncommitted database state. Independent repository reads and no test-transaction annotation avoid that false positive. A successful commit and a post-write conflict are both required.

Role tests use a real security configuration. Reader mutation supplies a valid CSRF token and a real reader authority, so a 403 proves authorization rather than a missing CSRF token. Anonymous read and manager success cases separate authentication and authorization from validation.

## Root-cause diagnosis

The native `window.confirm()` delete prompt caused browser automation/native-dialog interruption and weak keyboard/dialog consistency. The responsible layer was the frontend, not the API or database. Week 16 replaced both pet and owner prompts with an in-page HTML `<dialog>` in `index.html`, a confirm helper in `app.js`, and accessible styling in `styles.css`. The API delete policy remained unchanged. Browser retest showed the custom dialog completes and the API success/error message is displayed.

## Configuration and logging

JUnit tests use named H2 databases and do not use the personal datasource. MySQL evidence uses explicit `W16_MYSQL_URL`, `W16_MYSQL_USERNAME`, and `W16_MYSQL_PASSWORD` environment variables and an explicit database name containing `week16`. The test refuses to run when a URL is not clearly disposable. Test passwords are fictional and local-only.

Application logs do not print passwords, cookies, authorization headers, or full sensitive request bodies. Public error payloads use status/message/field details and omit SQL and stack traces.
