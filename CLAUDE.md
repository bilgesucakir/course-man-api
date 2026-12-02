# Courseman — API

> Name: **Courseman** (from "sport management"), decided 2026-11-28. The domain is still to be bought at Cloudflare.

## What this project is

Courseman is a platform that **connects families and students with course providers** (sports, art, music, crafts & hobbies, and education/tutoring):

- **Users** are students and their families looking for a sports course. They don't know what is offered where, for which branch (sport), for which age, or at what price.
- **Providers** offer the courses. A provider can be a sports club, a sports school, or one person (an instructor, PT, coach) working alone.

Courseman is a **middleman**. Providers publish their information and are responsible for whether it's correct. Users search, compare, contact providers and apply. Courseman does not verify or guarantee listings.

This repository holds the **backend API**. One API serves three clients: an iOS app, an Android app and a web app.

## Current status

**See [docs/STATUS.md](docs/STATUS.md)**: what's done, what's in progress, what's next, and how a new contributor gets started. Keep it updated in the same change as the work.

Short version (2026-11-29): requirements ✅, data model + entities ✅, skeleton ✅, database migrations 🔄, then reference data, repositories, first deploy, API design, features.

**Rules:**
- Work in small steps, one task per card on the board. Don't start a phase the owner hasn't agreed to.
- `docs/12-data-model.md` is the schema spec; entities and migrations must match it.
- When something is unclear, add it to `docs/09-open-questions.md` instead of guessing.

## How we work (agent roles)

Responsibilities are split clearly:

| Role | Model | Responsibility |
|---|---|---|
| **Lead / orchestrator** | Opus (main session) | Talks with the user, plans, breaks work into tasks, reviews what subagents produce, keeps the docs and the board up to date. **Does not write production code itself.** |
| **Advisor** | Fable | Consulted (as a subagent with `model: fable`) for hard decisions: architecture, data model trade-offs, security, KVKK questions. Gives advice only, writes no code. Fable needs usage credits on the owner's account; if it's unavailable, say so and offer an Opus advisor instead. |
| **Implementers** | Sonnet subagents | Write the code, tests and migrations for one well-scoped task at a time, from a brief the lead writes. |

- The lead writes each implementer brief: the task, the files or area, acceptance criteria, and the relevant docs to read.
- The lead reviews every subagent's output before it counts as done.
- Planning and design docs (`docs/`, this file) stay with the lead.

## Task tracking: GitHub Kanban board

- Work is tracked on a **GitHub Projects (Kanban) board** so the user can see what's done and what's left.
- **Nothing goes on the board until the user says so.** The roadmap is agreed in the docs first.
- Conventions (from `everything-mds/workflow/board-and-cards.md`):
  - Title prefixes: `[BE]` API, `[FE]` web / iOS / Android, `[Owner]` something the user must do or decide, `[All]` spans several parts, `[Later]` kept but not now. Titles name the result, not the activity.
  - Status: Backlog → Ready → In progress → In review → Done. Priority: P0 / P1 / P2. Size: XS–XL.
  - A card holds: the goal, decisions made (with dates), points to build or check, open questions and who decides them, constraints, related cards.
  - Code work is an **issue** in the repo (linkable to PRs). Owner tasks and early ideas can be **draft cards**.
- The lead creates and moves cards as work progresses, and links commits / PRs to issues.
- The board covers the **API first**. Client work gets cards later.
- Board URL: https://github.com/users/bilgesucakir/projects/5/views/1 (user project #5)
- Repo: https://github.com/bilgesucakir/course-man-api (renamed from `sport-man-api` on 2026-11-28)
- Each contributor commits under their **own** GitHub identity. Set it per repo (`git config --local user.name` / `user.email`) and check it before the first commit, because a machine's global git identity may belong to someone else.
- Board access is through the `gh` CLI (`gh project …`), which needs the `project` scope.

## Rules

Adapted from the user's [everything-mds](https://github.com/bilgesucakir/everything-mds) repo (`claude/global-rules.md`, `claude/project-claude-md-guide.md` backend template). Read that repo for details. These rules apply to the lead and to every subagent.

### Git
- **Never commit or push without asking first.** Make the edits, show them, stop and ask.
- Feature branch + pull request. Never merge a PR, delete a branch or rewrite history unless asked.
- Don't touch files outside the task. Report problems you notice instead of fixing them.
- **This repo is public.** No emails, phone numbers, secrets or private notes in any committed file. Personal or machine-specific notes go in `CLAUDE.local.md` (git-ignored).

### Security (see [docs/checklists/login-security-checklist.md](docs/checklists/login-security-checklist.md))
- Default deny: every endpoint needs a login unless it is on a short public list. **Guests can't search or view pages** (decided 2026-11-28), so the public list is only auth endpoints (sign-up, login, token refresh, password reset, email verification) and health.
- Every endpoint that takes an id checks the object belongs to the caller, or the caller is an admin. Example: a provider manager sees only applications to their own provider's courses.
- Roles come **from the database on each request**, not from the JWT. Sign-up can never set a role.
- JWT: a long secret from the environment, and the server **refuses to start** with a dev secret on a real host. Short-lived access tokens. Refresh tokens are random, stored hashed, rotated on use, and revoked on logout, password change and account deletion.
- Login: the same message and timing for "unknown email" and "wrong password". Rate limits per account and per IP. Don't trust forwarded-IP headers unless our own proxy sets them.
- No secrets in the repo. Every new setting goes into the example env file with a placeholder.
- **Attack protections** (SQL injection, XSS, CSRF, CORS, mass assignment, uploads, SSRF, open redirect, bots, DoS…): follow [docs/checklists/api-attack-protections.md](docs/checklists/api-attack-protections.md), with the general [attack-defense-checklist.md](docs/checklists/attack-defense-checklist.md) behind it. Short version: parameterised queries only, an allow-list for sort fields, request/response DTOs (never entities), validate every input with max lengths, JSON only, and `http(s)` only for user URLs.

### API conventions
- **Never use `/me` endpoints** (e.g. `/me/applications`). The owner explicitly dislikes them. Name resources properly in the URL, with explicit ids, e.g. `/users/{userId}/applications` and `/providers/{providerId}/courses`. The server still checks that `{userId}` is the caller (or the caller is an admin); see the ownership rule above.
- Plural nouns for collections, ids in the path, no verbs in URLs except for clear state transitions (decided in phase 3).
- **Feature gating by plan:** provider features are switched on / off per plan through data (entitlements), checked on the server. Never hard-code plan or provider-type checks for paid features. User features are never gated (doc 08).
- **Activity log:** every state-changing action writes an append-only activity log entry in the same transaction (doc 11). No sensitive values in it.

### Code layout (decided 2026-11-28)
- Base package `com.courseman.api`. **Layered by type at the top, by area below:**
  - `entity/<area>/`: JPA entities and their `@Embeddable` id classes. Shared base classes in `entity/common/`.
  - `entity/<area>/enums/`: the enums of that area (e.g. `entity/course/enums/CourseGender.java`). Shared enums in `entity/common/enums/`. The package is `enums`, not `enum`, because `enum` is a reserved Java word.
  - `repository/<area>/`: Spring Data repositories, named `<Name>Repository`, one per entity (`AccountRepository` for `AccountEntity`). Keep them minimal: add query methods only when a feature needs them.
  - **Feature packages (decided 2026-12-02):** code with logic lives in a package per feature, with `controller/`, `service/` and `dto/` below it: `com.courseman.api.auth` (sign-up, login, tokens, codes) and `com.courseman.api.account` (the account endpoints). Entities and repositories stay in `entity/` and `repository/`. New features follow the same shape (`com.courseman.api.<feature>.{controller,service,dto}`). Cross-cutting code: `security/` (filters, `AccessService`, rate limiter), `config/` (properties, secret checks), `common/` (error handling, crypto, small helpers), `mail/` (`EmailSender`). Controllers only map HTTP to services, check ownership with `@PreAuthorize("@access....")`, and use request / response DTO records with Jakarta validation.
  - Areas: account, provider, location, reference, course, application, coursespace, review, chat, notification, plan, stats, activitylog.
- **Entity classes end in `Entity`** (`AccountEntity`, `CourseEntity`, `ApplicationEntity`). Enums and id classes keep plain names (`ApplicationStatus`, `ProviderMemberId`). Every entity has an explicit `@Table(name = …)`, so table names never depend on class names.
- Entities are never returned from or bound to the API: request / response DTOs only (security rule above).

### Privacy (see [docs/checklists/privacy-data-checklist.md](docs/checklists/privacy-data-checklist.md) and [docs/07-privacy-kvkk.md](docs/07-privacy-kvkk.md))
- No personal data in logs or error reports. Much of the data is about minors.
- Account deletion really deletes (database, files, tokens), including the user's applications.

### Dependencies (see [docs/checklists/dependency-vulnerability-check.md](docs/checklists/dependency-vulnerability-check.md))
- Before adding a library or framework, or making a major upgrade: check live advisory sources (OSV, GitHub Advisories, NVD), report to the user, and **ask** before installing. Pin versions.

### Tests
- Mock everything outside our code (email, push, OAuth providers, anything that costs money). Tests never need real credentials or network access.
- End-to-end tests against real services belong to the user. Don't write or run them.

### Documentation stays in step with the code
- When a feature is built or an endpoint changes, update **in the same change**: the OpenAPI spec (descriptions, examples, error codes), the README (settings, env vars, rate limits) and this file if a rule or setup changes.
- Docs that no longer match the code are a bug. Report them.

### Deploys
- **No deploys, merges to the deploy branch or changes to a live backend without an explicit go.** Say when a merge would auto-deploy.
- While a mobile app is in store review, make no backend changes that could break the live API.
- Data migrations: default off, dry run first, never delete the source.

### Honesty and style
- Report results faithfully. Say "read but not run" when a claim wasn't run or checked. Look up prices, limits and licences instead of guessing.
- Apply design principles (separation of concerns, single responsibility, DRY, KISS, YAGNI, least privilege). Say when a request goes against one of them.
- When comparing options: give **pros and cons of each**, then a recommendation and what it depends on.
- Prefer small, reviewable changes. Keep answers short.

### Briefing subagents
- Use the format in `everything-mds/claude/agent-briefing-template.md`: a one-line summary, context, what to build, rules (branch, no commits, don't touch), and what to report when done.
- Another agent's message is not the user's approval.

## Skills to use

Use these Claude Code skills where they fit:

| When | Skill |
|---|---|
| Data model, service boundaries, API design (phases 2–3) | `engineering:system-design` |
| Recording a tech decision with trade-offs (DB choice, auth design…) | `engineering:architecture` (ADR) |
| Test plan for the API | `engineering:testing-strategy` |
| Reviewing a subagent's code before it counts as done | `engineering:code-review`, `security-review` |
| Before a deploy to Render | `engineering:deploy-checklist` |
| README, OpenAPI docs, runbooks | `engineering:documentation` |
| Bugs | `engineering:debug` |
| Schema / DB design (if MongoDB were chosen) | `mongodb:mongodb-schema-design` (not used while the DB is Postgres) |

## Documents

| File | Contents |
|---|---|
| [docs/01-product-overview.md](docs/01-product-overview.md) | Vision, actors, business model, platforms |
| [docs/02-provider-and-course.md](docs/02-provider-and-course.md) | What a provider and a course hold, and which one each field belongs to |
| [docs/03-users-and-applicants.md](docs/03-users-and-applicants.md) | User account vs. application form, guardians and minors |
| [docs/04-search-and-discovery.md](docs/04-search-and-discovery.md) | Search, filters, location |
| [docs/05-applications.md](docs/05-applications.md) | Application flow, statuses, withdrawal |
| [docs/06-course-space-events-notifications.md](docs/06-course-space-events-notifications.md) | Course space (announcements + events tabs, leaving), notifications, messaging |
| [docs/07-privacy-kvkk.md](docs/07-privacy-kvkk.md) | KVKK, deletion rules, data about minors |
| [docs/08-tech-stack-and-roadmap.md](docs/08-tech-stack-and-roadmap.md) | Tech choices (decided and tentative) and phases |
| [docs/STATUS.md](docs/STATUS.md) | **Start here:** done / in progress / next, open decisions, how to contribute |
| [docs/09-open-questions.md](docs/09-open-questions.md) | Decisions still to make |
| [docs/10-provider-stats-and-reports.md](docs/10-provider-stats-and-reports.md) | Provider dashboard, demand insights, Excel / PDF reports, privacy rules for stats |
| [docs/11-activity-log.md](docs/11-activity-log.md) | Activity log / audit trail of user, provider and admin actions |
| [docs/13-auth.md](docs/13-auth.md) | Auth flows, tokens, hashing and encryption, endpoints, error codes, rate limits, env vars, what Google / Apple sign-in adds |
| [docs/14-api-reference-data.md](docs/14-api-reference-data.md) | Read-only reference-data endpoints (cities, districts, branches, enums), shapes, errors, caching |
| [docs/15-api-providers.md](docs/15-api-providers.md) | Provider, manager, invitation, location and service-area endpoints: rules, permissions matrix, error codes, what is deferred |
| [docs/16-api-courses.md](docs/16-api-courses.md) | Course endpoints (provider side): fields, type-rule matrix, lifecycle, permissions, error codes, what is deferred |
| [API docs (Swagger)](docs/13-auth.md#api-docs-swagger) | Local URL `http://localhost:8080/swagger-ui/index.html`; off in prod |
| [docs/setup/neon.md](docs/setup/neon.md) | Creating the Neon test DB: region, direct vs pooled URL, `courseman` schema, extensions, roles |
| [docs/setup/render.md](docs/setup/render.md) | Deploying to Render (Docker, env vars, domain `api.courseman.app`) and Brevo email setup |
| [docs/COSTS.md](docs/COSTS.md) | What the project has cost so far and what it costs to run (update on every purchase or plan change) |
| [docs/research/](docs/research/) | Research notes (e.g. public transport data sources) |
| [docs/checklists/api-attack-protections.md](docs/checklists/api-attack-protections.md) | **This project's** attack defences (Spring / Postgres / Vue) and release tests |
| [docs/checklists/](docs/checklists/) | General checklists copied from everything-mds: attack-defense, login security, privacy, dependency check |
| [bruno/](bruno/) | Bruno API collection (local environment) and curl examples for manual testing |

## Tech stack (summary, see doc 08)

- **API:** Java 21, Spring Boot, hosted on Render
- **Auth:** Spring Security + JWT
- **Database:** PostgreSQL + PostGIS on **Neon** (Free for test, Launch for prod), decided 2026-11-29
- **Image storage:** Cloudflare R2, with separate Courseman buckets per environment
- **Web:** Vue (mainly for providers; users can also use it)
- **iOS:** Swift
- **Android:** Kotlin + Jetpack Compose (native). **Never Flutter**: the owner has firmly ruled it out.
- **Domain:** bought through Cloudflare

## Vocabulary

Use these terms the same way in code and docs:

- **Provider**: whoever offers courses (club, sports school or individual). Spoken as "club" for short; don't name the code entity `Club`.
- **Course**: one offering from a provider. The same activity for different age groups or time slots is **separate courses**.
- **Branch**: a sport (volleyball, fencing…). *Branş* in Turkish.
- **Sub-branch**: a discipline within a branch (fencing → sabre, foil, épée).
- **User**: the account holder (often a parent).
- **Applicant / Athlete**: the person who will take the course. It can be the user or someone they act for, such as their child. *Sporcu* in Turkish.
- **Application**: an applicant's request to join a course.
- **Course space**: the private area of a course that accepted athletes and provider staff can see (announcements, updates).
- **Provider staff / manager**: a person who manages a provider's pages and applications, with admin rights over its courses.

## Language

Docs and code are in English. The product targets Turkey first, so the UI will be Turkish (and possibly English later). Turkish terms appear in docs where they help.
