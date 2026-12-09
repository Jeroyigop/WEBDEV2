# Week 18 Final Examination Submission

## Project Identity

- **Problem**: Pet Clinic Management System — manage pets, owners, and vet visits with secure authenticated access
- **Student(s)**: [Student Name], [Student ID]
- **Repository**: https://github.com/[username]/WEBDEV2
- **Finals branch**: https://github.com/[username]/WEBDEV2/tree/finals
- **Requirements met**: CO7–CO9 (Full-stack release, security, transaction integrity, testing/release)

## Unlisted Walkthrough Video

- **YouTube URL**: [insert unlisted URL here]
- **Verified playback**: Confirmed in signed-out/private browser window

### Timestamp Index

| Time | Section |
|------|---------|
| 0:00 | Project & release identity, repository, finals branch |
| 1:30 | Architecture trace: vanilla JS → controller/DTO → service → repository/JPA → MySQL |
| 4:45 | Authenticated browser workflow: login, list/detail, create, update, delete (pets & owners), relationship selection, report/filter/pagination, reload persistence, loading/empty/error states |
| 12:00 | Negative & security cases: invalid input, 404, duplicate/conflict, anonymous 401, reader 403, manager 200, logout + rejected access, CSRF missing-token 403, valid-token 200, direct API checks |
| 18:30 | Business integrity: multi-record intake transaction success; forced failure after first mutation — verify no partial MySQL changes; concurrency handling & `@Transactional` boundary explanation |
| 23:15 | Testing & release: run automated tests (28 pass, 2 skipped MySQL), interpret results, explain one fixed defect, demonstrate packaged startup/restart persistence (H2), identify env var names |
| 27:00 | Individual defense: contribution, design tradeoff, root-cause diagnosis, known limitations |

## Contributor Declarations

| Student | Contribution |
|---------|-------------|
| [Student Name] | Full-stack implementation: vanilla JS frontend, Spring Boot REST API (controllers, services, repositories, DTOs, validation, centralized errors), MySQL schema/seed/migration, security (BCrypt, session/CSRF, roles, ownership), multi-record transactional workflow, automated tests, packaging, documentation |

## Application Path

- Packaged JAR: `target/webdev2-0.0.1-SNAPSHOT.jar`
- Frontend entry: `src/main/resources/static/index.html`
- API base: `/api`
- Health: `/api/health`
- CSRF: `/api/csrf`
- Principal resources: `/api/pets`, `/api/owners`
- Joined report: `/api/reports/pet-visits`
- Transactional intake: `POST /api/intake` (creates owner + pet + visit atomically)

## INFOMAN1 Reference

- Not applicable / separate repository: [link if applicable]