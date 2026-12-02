# Project Status
Courseman is a platform that connects families and students with course providers: sports, art, music, crafts & hobbies, and education/tutoring.

**Read this first if you're new to the project.** It says what's done, what's in progress, what's next, and how to start contributing. Updated in the same change as the work it describes.

_Last updated: 2026-12-02_

---

## 1. Where we are

| Phase | Status | Output |
|---|---|---|
| 1. Requirements | ✅ Done | `docs/01`–`docs/11`, `docs/checklists/`, `docs/research/` |
| 2. Data model | ✅ Done | `docs/12-data-model.md` + JPA entities in `src/main/java/com/courseman/api/entity/` |
| 4a. Skeleton | ✅ Done | Spring Boot 4.1.3 app, config, profiles |
| 4b. Database migrations | ✅ Done | Flyway 12.4.0 + `V1__initial_schema.sql` applied to the Neon test DB; Hibernate `validate` passes |
| 4c. Reference data | ✅ Done: geography (81 il, 973 ilçe, 32,354 mahalle in V2) · branches (V3–V5 sports; V7 adds 4 more course types: now 22 categories, 152 branches, 116 sub-branches, 83 search aliases) · district centre points (V6, GeoNames, all 973) | `V2__geography_neighborhood_and_seed.sql` (generator in `tools/geo-seed/`), `V3__branch_categories_aliases_and_seed.sql`, `V4__more_branches.sql`, `V5__remove_beyzbol5.sql`, `V6__district_centroids.sql`, `V7__course_types_and_new_branches.sql` (generator in `tools/district-centres/`), `docs/research/branch-list.md`, `docs/research/course-types.md` |
| 4d. Repositories + DB tests | ✅ Done: repositories (46, minimal; methods added per feature) · DB tests (10, Testcontainers + PostGIS, all pass; skip without Docker) | `src/main/java/com/courseman/api/repository/` |
| 4e. Auth | ✅ Done (PR #7, merged 2026-12-02): email + password, Google + Apple sign-in, our JWTs, refresh rotation, roles from DB, email codes, password reset, account deletion (Apple token revoked), linking, Apple notifications, rate limits; 76 tests | `docs/13-auth.md`, branch `feature/auth` |
| 4e-web. Web skeleton | ✅ `courseman-vue-ui` (c451e8e): login, sign-up, email code, forgot password, Google + Apple buttons; email login tested end to end | separate repo |
| 5. First deploy (test) | ⏳ | Dockerfile, Render service (Frankfurt) → Neon test |
| 3. API design | ⏳ | OpenAPI spec: endpoints, auth / roles, errors, pagination, search |
| API step 1. Reference data endpoints | ✅ Done (#9, branch `feature/reference-data`) | provinces → districts → neighbourhoods, types → categories → branches, disability types, lesson formats; + OpenAPI docs (springdoc 3.2.0, approved) |
| API step 2. Providers | ✅ Done (#10, branch `feature/providers`) | provider page, managers (owner / staff), locations, service areas |
| API step 3. Courses | ✅ Done (#11, branch `feature/courses`) | all course fields, type rules (Eğitim grades, V9), schedule, fees, equipment |
| API step 4. Users and applicants | ⏳ Open (#12) | profile, people a user acts for, branch interests |
| API step 5. Search and discovery | ⏳ Open (#13) | filters incl. type, distance (PostGIS), Turkish-insensitive text search |
| API step 6. Applications | ⏳ Open (#14) | apply, health data, consents, status flow, 2-year deletion job |
| API step 7. Course space | ⏳ Open (#15) | announcements, events, notifications, device tokens |
| API step 8. Chat, reviews, reports | ⏳ Open (#16) | |
| API step 9. Stats, activity log, admin | ⏳ Open (#17) | |

Phase numbers follow `docs/08-tech-stack-and-roadmap.md`. Money spent and running costs: `docs/COSTS.md`. Work happens in small steps, each one a card on the board.

## 2. Done so far

| Date | What | Commit |
|---|---|---|
| 2026-11-28 | Requirements docs, rules (CLAUDE.md), checklists | `4794d4e` |
| 2026-11-28 | Spring Boot skeleton + 42 JPA entities, data model doc | `1343241` |
| 2026-11-29 | Database switched to Neon, Neon setup guide, data model gaps closed | `ade88f8` |
| 2026-11-29 | Flyway + V1 migration: 43 tables in schema `courseman`, 68 CHECK rules, partial unique indexes, 130 indexes; app reads `.env`; Hibernate `validate`; verified on Neon test (app starts, health UP) | `ab15106` |
| 2026-11-29 | Geography seed (V2): 81 provinces with plate codes, 973 districts, 32,354 mahalle, `neighborhood` table + optional mahalle on location / user home; generator + NOTICE | `2b093a8` |
| 2026-11-29 | Branch seed (V3): `branch_category` (9 browsing groups), `branch.featured`, `branch_alias` search words, 64 branches / 88 sub-branches; applied to Neon test | `d744cde` |
| 2026-11-30 | More branches (V4) from the owner's federation list: Beyzbol, Softbol, Korfbol, Kriket, Pickleball, Geleneksel Güreşler, Bilek Güreşi, Halter + aliases; Beyzbol5 removed again in V5 (owner decision); applied to Neon test | `8f5e8a6` |
| 2026-11-30 | District centre points (V6): one point per district for all 973 from GeoNames (CC BY 4.0), matched by name and checked against V2 slugs; NOTICE updated. Q25c decided (2-year deletion of rejected / withdrawn applications) | `89cc9d8` |
| 2026-11-30 | Spring Data repositories: one per entity (46), minimal (slug / email lookups only); app starts against Neon test | `2f2e89b` |
| 2026-12-02 | Renamed Sportsman → **Courseman** (repo `course-man-api`, package `com.courseman.api`, schema `courseman`); new Neon project rebuilt from V1–V7. Five course types (`CourseType`: Spor, Sanat, Müzik, El İşi & Hobi, Eğitim) on `branch_category` and `course`, `course.lesson_format` (birebir / grup), V7 seeds 13 categories / 80 branches for the new types. Database tests (Testcontainers, 8+ tests); email lookups made case-insensitive (citext cast) | (this change) |
| 2026-12-02 | Authentication (PR #7): email, Google, Apple, roles, codes, deletion; web skeleton in `courseman-vue-ui`; costs doc | `2065430` |
| 2026-12-02 | API step 1: reference data endpoints (`docs/14-api-reference-data.md`), OpenAPI / Swagger docs (springdoc 3.2.0, local only); API and UI steps on the board | `a473b32` (PR #18) |
| 2026-12-03 | API step 2: providers, managers (owner / staff, email invitations), locations (accessibility, transit stops), service areas, completeness check, activity log; V9 (default plan, invitations); Bruno collection with curl examples (`bruno/`) | `5a2cbac` (PR #19) |
| 2026-12-03 | API step 3: courses (type rules, Eğitim grades, schedule, price, equipment, fees, publish / unpublish / archive / duplicate, accepting applications); V10; location-in-use check; open questions: organizations, product name | (this change) |

## 3. In progress

- **Courseman now has five course types.** Sport rules (doc 01–11) apply to SPORTS; rules for the other four types are decided (2026-12-02, `docs/research/course-types.md`): height / weight, tryout and gender are sports only; health warnings optional for all; Eğitim uses grade ranges (1.–12. sınıf, university, all levels) instead of age; online allowed for all. Grade range migration + enforcement come with the course feature. Search must filter by type. Database tests: 10, all pass (2026-12-02).

### Notes from the auth step
- Decisions (2026-12-02): Argon2id passwords (BouncyCastle 1.87), our own HS256 JWTs (15 min) + rotating refresh tokens (30 days, stored hashed), roles from the database on every request. Unverified accounts can log in but are blocked until they enter the 6-digit email code. A provider's only owner can't delete their account until ownership is handed over. Sign-up answers 202 without tokens (doesn't reveal whether the email exists); the app logs in right after.
- Email provider: chosen at deploy (owner is comparing prices). Until then the local profile prints codes to the console (account id only, no email address).
- Owner setup: Google Cloud project "Courseman" with consent screen (testing mode) and the **web** OAuth client are done (2026-12-02); the client id goes in `.env` as `GOOGLE_CLIENT_IDS`. iOS / Android clients come with the apps. Apple: developer account exists; Team ID, Sign in with Apple key (.p8) and App ID to be created. Domain **`courseman.app`** bought (2026-12-02). Apple: App ID `com.courseman.app` (primary, Sign in with Apple) and Services ID `com.courseman.web` (web, domain `test.courseman.app`, return URL `https://test.courseman.app/auth/apple/callback`; no localhost allowed). Apple server-to-server notification URL (one per app group) is set to `https://api-test.courseman.app/api/v1/auth/apple/notifications`: **switch it to `api.courseman.app` at launch.**

### Notes from the district centre step
- GeoNames gives a representative point (usually the district seat), not a geometric centroid. Good enough for "near me" service areas.
- 49 "Merkez" districts match the GeoNames row named like the province; 19 Mayıs = "Ondokuzmayıs"; Şemdinli = "Şemdinni" (manual rule in the tool). 5 points are > 150 km from their province median (Gazipaşa, Konya Ereğli / Halkapınar / Kulu, Anamur): checked, they are correct (large provinces).

### Notes from the branch step
- Decisions are in `docs/research/branch-list.md` (section 5). No Zumba anywhere; "crossfit" is only a search alias. EMS is left out (undecided). Motosiklet and Otomobil Sporları are excluded.
- Aliases are stored lowercase. The search code will also fold Turkish characters (ı/i, ş/s…), so "kisisel" finds "kişisel".
- The database doesn't check that an alias's sub-branch belongs to the same branch: the admin code must.

### Notes from the geography step
- Names were cleaned with a fixed rule (the source had lowercased Turkish capitals wrongly) and all 81 provinces / 973 districts match the official list exactly. Villages (*köy*, mevkii, mezra, yayla) are excluded.
- **Never edit an applied migration** (V1, V2…): Flyway checks the checksum. Data fixes go in a new migration (V3…). One exception so far: the Courseman rename (2026-12-02) changed the schema name inside V1–V6 and the Neon test DB was rebuilt from scratch.
- Source data credit is in `NOTICE` (MIT). The raw source JSON isn't committed; `tools/geo-seed/README.md` explains how to rebuild V2.

### Notes from the migration step
- Rules that can't be database constraints are left to the service code (when it's written): 18+ at sign-up, guardian for minors, application status transitions, every accessibility question answered, at least one owner per provider, disability types required when approach ≠ STANDARD, "Other" text required when OTHER is picked, review eligibility, `http(s)`-only links, delete order on provider deletion.
- `course.location_id` has no ON DELETE action: deleting a location that a course uses fails until the service handles it.
- The Neon test DB runs **PostgreSQL 19**; Flyway 12.4.0 has verified up to 18 and logs a warning. It works. Pick 17 or 18 for prod unless Flyway supports 19 by then.
- Adding a value to an enum (e.g. a new consent type) needs a migration too, because the database checks the allowed values.

## 4. Next steps (in order)

1. Finish the API first (steps 1–9 below, cards #9–#17), then the web and mobile UIs. Owner: test Google sign-in on the web (localhost) when convenient.
2. First deploy of the skeleton to Render (test), connected to Neon test.
3. API design (OpenAPI), starting with auth.
4. Features, one by one.

## 5. Decisions that are still open

See `docs/09-open-questions.md` ("Still open"). Main ones:
- Prod database: Neon Launch (or Render) and the **KVKK legal check** before launch (data stored abroad, minors' data, height / weight).
- A limited `courseman_app` database role for the running API (after the first migrations).
- Spring Boot 4.2 upgrade: later, once it has had a few patch releases.

## 6. Key decisions (short version)

| Topic | Decision | Where |
|---|---|---|
| Backend | Java 21, Spring Boot 4.1.3, Maven | doc 08 |
| Database | PostgreSQL + PostGIS on **Neon** (Free for test, Launch for prod) | doc 08, `docs/setup/neon.md` |
| Images | Cloudflare R2, separate Courseman buckets | doc 08 |
| Hosting | Render, Frankfurt | doc 08 |
| Auth | Spring Security + JWT; email + password, Google, Apple | doc 08 |
| Clients | Vue web (providers first), Swift iOS, Kotlin + Jetpack Compose Android (never Flutter) | doc 08 |
| Code layout | `com.courseman.api.entity.<area>` with `…Entity` classes, enums in `entity/<area>/enums` | CLAUDE.md |
| API style | No `/me` endpoints; explicit ids + ownership checks | CLAUDE.md |

---

## 7. How to start contributing

### Accounts you need
- **GitHub:** access to the repo `bilgesucakir/course-man-api` and the project board (ask the owner for both invites).
- **Neon:** ask the owner to give you access to the `courseman-test` project, or to create a **Neon branch** of it for you, so your experiments don't affect hers. Never share database passwords in chat or commits.

### Your machine
1. Install **JDK 21** and an IDE (IntelliJ IDEA recommended). Maven isn't needed; the repo has the Maven wrapper (`mvnw`).
2. Clone the repo **outside OneDrive / cloud-synced folders** (sync can lock files during git operations):
   ```
   git clone https://github.com/bilgesucakir/course-man-api.git
   ```
3. **Set your own git identity for this repo**, so your commits show as you:
   ```
   git config --local user.name "<your GitHub username>"
   git config --local user.email "<your email>"
   ```
4. Create a **`.env`** file in the repo root (it's git-ignored), using `.env.example` as the template and your Neon connection details. See `docs/setup/neon.md` for the format.
5. Build: `./mvnw -DskipTests package` (Windows: `mvnw.cmd -DskipTests package`). Run: `./mvnw spring-boot:run`, then open `http://localhost:8080/actuator/health`.
6. Tests: start Docker Desktop (`docker desktop start`), then `./mvnw test` (Windows: `mvnw.cmd test`). The database tests start a throwaway PostGIS container; without Docker they are skipped.

### How we work
- **Read `CLAUDE.md`** first: rules for git, security, privacy, dependencies, docs and the code layout. They apply to people and AI assistants alike.
- **Branches:** one feature branch per task, then a pull request. Don't push straight to `main` unless the owner says so.
- **Board:** every task is a card on the GitHub project board (prefixes `[BE]`, `[FE]`, `[Owner]`, `[All]`, `[Later]`). Move your card as you work.
- **New libraries:** check for known vulnerabilities first, and ask the owner (see `docs/checklists/dependency-vulnerability-check.md`).
- **Docs move with the code:** when you change behaviour, update the relevant doc (and this file) in the same change.
- **Product decisions** (anything marked "decided" in `docs/`) go through the owner.
- **Using Claude Code:** it reads `CLAUDE.md` automatically. Keep personal notes in `CLAUDE.local.md` (git-ignored).
