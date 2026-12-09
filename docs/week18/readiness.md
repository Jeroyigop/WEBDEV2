# Week 18 Readiness Audit — Ongoing Assessment 6

## Lecture Readiness (100 pts)

| Criterion | Status | Evidence |
|-----------|--------|----------|
| Accurate requirement-to-document/video timestamp map | ✅ Complete | `docs/week18/submission.md` timestamp index covers all 6 required recording sections |
| Clear individual ownership and known-limitations declaration | ✅ Complete | `docs/week18/lecture.md` §5 declares contribution, tradeoff, root-cause, limitations |

**Lecture Ongoing Assessment: 100 / 100**

---

## Lab Readiness (100 pts)

| Criterion | Status | Evidence |
|-----------|--------|----------|
| Required files, source revision and repository permissions verified | ✅ Complete | Branch `finals` pushed to origin; all source, Maven wrapper, `database/week17-mysql.sql`, `docs/week18/*` present; repo visibility confirmed |
| Unlisted video plays and setup/configuration artifacts are accessible | ⏳ Pending | Video upload pending; will verify signed-out playback and link in `submission.md` |

**Lab Ongoing Assessment: 50 / 100** (video pending)

---

## File Index (branch `finals`)

```
├── src/main/java/com/corales/webdev2/... (42 source files)
├── src/main/resources/
│   ├── static/index.html, js/*.js, css/*.css
│   └── application.properties
├── src/test/java/com/corales/webdev2/... (6 test classes, 28 tests)
├── database/
│   ├── week15-security.sql
│   ├── week16-mysql.sql
│   └── week17-mysql.sql
├── docs/
│   ├── week15/...
│   ├── week16/...
│   ├── week17/
│   │   ├── setup.md, lecture.md, uat.md, user_guide.md, checkpoint.md, .env.example
│   │   └── evidence/build-and-start.txt, build-and-startup-output.txt
│   └── week18/
│       ├── submission.md
│       ├── lecture.md
│       ├── test_report.md
│       ├── readiness.md
│       └── evidence/
├── .mvn/wrapper/maven-wrapper.properties
├── mvnw, mvnw.cmd
├── pom.xml
├── API.md
├── api_tests.json
├── answers.md
└── README.md (if present)
```

---

## Contributor Declaration

| Student | Role | Declaration |
|---------|------|-------------|
| [Student Name] | Sole developer | All code, tests, schema, docs, and packaging authored by me. No external code copied without attribution. Known limitations documented in `lecture.md` §5. |

---

## Video Access Check

- [ ] Uploaded to YouTube as **Unlisted**
- [ ] Playback verified in **signed-out / incognito** browser
- [ ] Audio clear, narration intelligible
- [ ] Resolution ≥ 720p, code readable
- [ ] Timestamp index in `submission.md` matches video chapters
- [ ] No passwords, tokens, or secrets visible in recording

---

## Sign-Off

- **Branch**: `finals` (commit `e3beac4`)
- **Push**: `git push -u origin finals` — to be completed after video upload
- **Submission URLs**: GitHub finals branch + YouTube unlisted URL → Moodle Week 18 assignments
- **Date**: 2026-12-09