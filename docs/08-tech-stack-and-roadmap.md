# 08: Tech Stack and Roadmap

## Decided

| Part | Choice | Notes |
|---|---|---|
| API language | **Java 21** | LTS. The version isn't critical, 21 is the default. |
| API framework | **Spring Boot** | |
| API hosting | **Render** | |
| Web app | **Vue** | Main channel for providers |
| iOS app | **Swift** | Same App Store process the user already went through with the Wingmark iOS app |
| Domain | **Cloudflare** | Name: **Sportsman** (decided). Domain not bought yet. |
| Android | **Kotlin + Jetpack Compose** (native, NOT Flutter) | Decided 2026-11-28 |
| Auth | **Spring Security + JWT** | The API issues and checks its own tokens. Supabase Auth is not used. Details (access/refresh token lifetimes, revocation) go in phase 3. |
| Login methods | **Email + password, Google, Sign in with Apple** | All three issue our own JWT after verification. Apple is required on iOS because Google sign-in is offered. |

## Tentative / to discuss

### Database: ✅ Supabase (PostgreSQL), decided 2026-11-28
- Used as a **plain Postgres database** (+ PostGIS) from Spring Boot over JDBC / JPA. Supabase Auth and Supabase Storage are not used (we use JWT and R2).
- One project per environment: `sportsman-test` now, `sportsman-prod` later. The free plan allows 2 active projects.
- ⚠️ Free projects **pause after 1 week of inactivity**. For test: accept it and resume by hand, or keep it awake with the regular health check (allowed? **(check Supabase terms)**). Prod will need a paid plan anyway (backups, no pausing).

Background notes:
- **Supabase is SQL.** It's managed **PostgreSQL** with extras (auth, storage, realtime). It has a free tier and cheap paid plans.
- PostgreSQL fits this project well: lots of related data (provider → courses → applications) and complex filtered search.
- **PostGIS** (supported on Supabase) handles "near me" distance search.
- Spring Boot connects to it like any Postgres database (JDBC / JPA). It can be used just as a database, without its other features.
- Auth is decided: Spring Security + JWT (not Supabase Auth).
- ⚠️ **Supabase Free projects are paused after 1 week of inactivity**, and an account can have only 2 active projects (checked 2026-11-28). That matters for a quiet test environment. Weigh it when choosing the DB (#26).

### Image storage (logos, provider and venue photos)

Expected volume is **small**: it's not a photo app. Rough estimate: 1,000 providers × ~10 photos × ~300 KB after compression ≈ 3 GB.

| Option | Free tier (checked 2026-11-28) | Pros | Cons |
|---|---|---|---|
| **Cloudflare R2** | 10 GB-month storage, 1M write ops, 10M read ops / month, **no egress fees** | Free downloads, so no surprise bill when images are viewed a lot. The domain is at Cloudflare too (e.g. `images.<domain>`). Already used for Wingmark, and covered in everything-mds `render-backend.md` | The free 10 GB is **per account**, so it's **shared with Wingmark**. Wingmark's growth uses up Sportsman's room. Also one more service to configure. |
| **Supabase Storage** | 1 GB storage, 5 GB egress + 5 GB cached egress, 50 MB max file | Same place as the DB if we pick Supabase | Small free storage and egress, with egress charged after that. Tied to Supabase, and the free project pauses when idle. |

✅ **Decided (2026-11-28): Cloudflare R2**, with:
- **a separate bucket per environment** (`sportsman-test`, `sportsman-prod`), never mixed with Wingmark's buckets
- **API tokens scoped to those buckets only**, so a Sportsman key can't touch Wingmark data
- images resized and re-encoded on upload (already required by the security checklist), keeping files around 100–300 KB
- a small **storage interface** in the code (e.g. `ImageStorage`), so switching to Supabase / S3 later only means a new implementation
- watching the shared 10 GB. If both apps together get close, R2 Standard is cheap beyond the free tier (~$0.015 / GB-month)- Alternatives to compare: Neon (serverless Postgres), or Render's own Postgres.

### Android: native without Flutter
On "Java libraries for the front end": the native options are:
- **Kotlin + Jetpack Compose**: Google's current recommended way. Modern, declarative UI, conceptually close to SwiftUI. **Recommended.**
- **Java + XML views**: the older approach. It works, but it's not where Android is heading.
- **Kotlin Multiplatform** (share logic with iOS): possible later, but more complex.

Kotlin runs on the JVM and works with Java libraries, so the Java background carries over. → Decide before the Android phase.

### Mobile apps: ✅ one app per platform (decided 2026-11-28)
- The account type (user / provider manager) decides which experience is shown after login.
- App review needs a demo account for each side.

### Other pieces to choose later
- Push: Firebase Cloud Messaging (Android + iOS) or APNs directly
- Email: transactional email service (e.g. Resend, Postmark, SES)
- Maps / geocoding: Google Maps, Apple MapKit, OpenStreetMap / Nominatim
- Image storage: Supabase Storage / Cloudflare R2

## Environments

| Env | Runs on | Database | Used for |
|---|---|---|---|
| **local** | Developer machine | Local Postgres (Docker) or a Supabase dev project | Day-to-day development |
| **test** | Render (free service, sleeps when idle) | Its own DB (e.g. Supabase project `sportsman-test`) | Testing from real phones and other devices. Seeded with fake data. |
| **prod** | Render (paid, always on) | Its own DB (`sportsman-prod`) | Real users. **Set up later**, just before the first real users. |

**How it's set up**
- One codebase. Spring profiles `local`, `test` and `prod` (`application-<profile>.yml`) only change settings.
- Schema changes are Flyway migrations, applied the same way in every environment.
- Secrets (DB password, JWT signing key, Google/Apple sign-in, email, push) are Render environment variables, never in git. Each environment has its own values.
- Deploys: push to `main` → test deploys automatically. Prod deploys on a release tag (e.g. `v1.0.0`) or by hand.
- Addresses (Cloudflare DNS): `api-test.<domain>` and later `api.<domain>`.
- Third parties are separate per environment: OAuth client IDs / redirect URLs, Firebase project, email sandbox in test.
- Never copy prod data into test (KVKK, minors' data).

**Testing from other devices** (no pilot clubs yet, so testing is ours)
- iOS simulator: `localhost` works.
- Android emulator: the host machine is `10.0.2.2`.
- Real phones on the same Wi-Fi: the PC's LAN IP (e.g. `192.168.1.x:8080`). Allow the port through the Windows firewall. iOS blocks plain HTTP unless the debug build has an exception.
- Real phones anywhere, with HTTPS: a **Cloudflare Tunnel** (`cloudflared`, free) to the local API, or just use the **test** environment on Render.
- Client builds pick the API address per environment: iOS build configurations, Android build variants, Vue `.env` files.

## Roadmap

**No target date.** Phases are finished when they're done well, not to a deadline.

**First client after the API: the provider web app (Vue)** (decided 2026-11-28). The owner tests both sides with test user and provider accounts, so the order isn't critical.

**One first release, no MVP / v1.1 split** (decided 2026-11-28). Everything in these docs is built for the first version: chat, course space with events, public transport, reviews, the full provider stats, Excel / PDF reports, the activity log. The work is still done **in small steps** (cards on the board), but nothing is planned for a "later" release except what's explicitly deferred: **provider billing / plan prices**.

| Phase | Output |
|---|---|
| 1. Requirements | These docs ✅ |
| 2. Data structures | Domain model, entities, relations |
| 3. API design | Endpoints, auth and roles, validation, errors, pagination, search |
| 4. API implementation | Spring Boot project, DB migrations, tests, in small steps (skeleton + test deploy first) |
| 5. Deploy | API on Render (test, then prod), DB live, environment config |
| 6. Clients | Provider web app (Vue) first, then iOS and Android |
| Deferred | Provider billing and plan prices (the feature-gating mechanism is built in from the start) |

## Business model

- **Users never pay. Every provider pays** (decided 2026-11-28).
- Prices and plans are decided **later**. There may be different plans, e.g. for individuals vs clubs, with different features.
- Payments between families and providers stay outside the app.

### Plans and feature gating (structural requirement, decided 2026-11-28)

The pricing isn't known yet, so **the structure must be flexible from day one**: it must be possible to turn features on or off per plan without code changes.

- Each provider is on a **plan** (e.g. "Individual", "Club"; names and prices later). The plan's default can depend on the provider type.
- Each plan has a set of **features / limits** (entitlements). Examples:
  - `MAX_COURSES` (e.g. 3 for individuals, unlimited for clubs)
  - `MAX_MANAGERS`
  - `STATS_FUNNEL`, `STATS_DEMAND_INSIGHTS`
  - `EXPORT_EXCEL`, `REPORT_PDF`
  - `COURSE_SPACE_EVENTS`
  - `FEATURED_PLACEMENT`
- **Checked on the server**, on every request that uses a gated feature (the web or app hiding a button is not protection, as in the security rules). A blocked call returns a clear error ("Not included in your plan").
- Plans and their features live in **data** (DB tables or config), not hard-coded `if (club)` checks. That way the pricing can change later without rewriting code.
- In the MVP every provider can be on one default plan with everything on. The mechanism exists, the limits come later.
- User features are **never** gated by payment.
