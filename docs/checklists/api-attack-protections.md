# API Attack Protections (Sportsman)

How **this project** (Spring Boot + PostgreSQL + Vue + mobile) defends against each attack.
- The general list of 20 attacks and their defences is [attack-defense-checklist.md](attack-defense-checklist.md), copied from everything-mds.
- Login, tokens and password reset are in [login-security-checklist.md](login-security-checklist.md).
- This file maps those to concrete Spring and Vue choices and adds risks specific to Sportsman. NoSQL injection and prompt injection don't apply (Postgres, no LLM).

> A review aid, not a guarantee. Re-check before every release. Subagent code is reviewed against this list.

## 1. SQL injection
- Only **parameterised queries**: Spring Data JPA methods, JPQL / native queries with `:params`. **Never** build SQL by string concatenation, including inside `@Query`.
- **Search filters** (doc 04) are built dynamically with JPA Specifications / Criteria API (or jOOQ). Never by appending strings.
- **Sorting:** `ORDER BY` columns can't be parameters, so only **allow-listed** sort fields are accepted (`distance`, `price`, `createdAt`…). Anything else → 400.
- Text search: escape `%` and `_` in `LIKE` input, or use Postgres full-text search with parameters.
- **Least privilege DB user:** the app's DB user can read and write data but can't change the schema in prod. Flyway migrations run with a separate user.

## 2. Cross-site scripting (XSS)
- The API only returns **JSON** (`Content-Type: application/json`). It never renders HTML from user input.
- **Vue escapes by default.** Never use `v-html` on user content (descriptions, announcements, notes).
- User text is **plain text** in the MVP (no rich text). If rich text is added later, sanitise on the server (OWASP Java HTML Sanitizer) with an allow-list.
- **URLs given by users** (provider website, social links) accept only `http://` and `https://`. That blocks `javascript:` links, which are a common XSS path.
- Email templates escape variables (Thymeleaf does by default).
- The web app sends a **Content-Security-Policy** header (no inline scripts, allow-listed origins).

- **Where the web app keeps tokens** (phase 3 decision): `localStorage` can be read by any injected script. Preferred: the access token in memory only, and the refresh token in an `HttpOnly; Secure; SameSite=Strict` cookie (then see CSRF below).

## 2b. Command and path injection
- The API never runs shell commands.
- File paths and names are always generated on the server (uploads use random names in object storage). User values never become paths.

## 3. Cross-site request forgery (CSRF)
- The API is **stateless, with JWT in the `Authorization: Bearer` header** and no session cookies, so browsers don't attach credentials automatically and CSRF doesn't apply. Spring's CSRF protection is disabled **only because of that**.
- ⚠️ If the web app stores the refresh token in a cookie (phase 3 decision), it must be `HttpOnly; Secure; SameSite=Strict`, scoped to the refresh path, with CSRF protection on that endpoint.
- Never put tokens in URLs or query strings.
- No state changes on `GET`.

## 4. CORS
- Allow-list exact origins per environment (e.g. `https://app.<domain>`, `https://app-test.<domain>`, localhost for local). **No `*`.**
- Mobile apps don't need CORS.

## 5. Broken object-level authorisation (IDOR / BOLA): **the #1 API risk**
- Every endpoint with an id checks ownership on the server:
  - users see only their own applications
  - provider managers see and change only their own provider's courses, applications and course spaces
  - course space content is visible only to accepted athletes and that provider's managers
- Use random, non-guessable ids (UUIDs) in URLs. This is a second layer, not a replacement for the checks.
- Tests cover "user A tries user B's id" for every such endpoint.

## 6. Broken function-level authorisation
- Role checks on the server (`@PreAuthorize` / security config): provider endpoints need a provider-manager account, admin endpoints need an admin. **Roles are loaded from the DB**, not trusted from the JWT.
- Default deny: everything needs auth except an explicit public list: sign-up, login, token refresh, password reset, email verification, health. **Search and provider / course pages require login** (guests not allowed, decided 2026-11-28).

## 7. Mass assignment
- **Request DTOs only.** Never bind request bodies straight onto JPA entities.
- Fields like `role`, `accountType`, `providerId`, `status`, `ownerId` and `createdAt` are **never** taken from the request body. They come from the authenticated user or the server.
- An application's status changes only through dedicated endpoints (accept / reject / withdraw) with their own checks.

## 8. Excessive data exposure
- Response DTOs return only what that caller should see. Public course pages never include applicant data. Provider managers see the applicant's form data only for their own courses.
- Never serialise entities directly (avoids leaking hashes, internal ids and lazy-loaded relations).

## 9. Input validation and resource limits (DoS)
- Bean Validation (`@NotBlank`, `@Size`, `@Email`, `@Min/@Max`, `@Pattern`) on every DTO, with **maximum lengths** on every string.
- Max request body size. Pagination is mandatory with a max page size (e.g. 50).
- Search: a radius cap (e.g. ≤ 100 km), a cap on the number of filters, and a statement timeout on queries.
- Rate limits **in layers**, as in the table in attack-defense-checklist §9:
  - at the edge: Cloudflare rate-limit / WAF rules once the API sits behind Cloudflare
  - global per IP
  - per route: login, sign-up, password reset, **application submit**, search
  - per user
  - daily caps on emails and pushes, per user and globally
- Return `429` with `Retry-After`. Counters live in memory while there is one instance. Move them to Redis if we scale out.
- Timeouts on every outgoing call (email, push, OAuth verification).
- An index for every search query. Watch slow-query logs.

## 10. File uploads (logos, photos)
- Allow-list types (JPEG, PNG, WebP) checked by **content**, not just the extension. **No SVG** (it can carry scripts).
- A size limit. Re-encode images and **strip EXIF** (it can hold GPS location).
- Random file names, stored in object storage (not the app filesystem), served from a separate domain or signed URLs.

## 11. SSRF
- The server **never fetches URLs supplied by users**. Website and social links are only stored and shown.
- If we ever fetch from public event sources (doc 06), only from a fixed allow-list of hosts.

## 11b. Open redirect
- **OAuth redirect URIs** (Google / Apple sign-in) are an exact allow-list per environment.
- Email links (verify email, reset password) point only to our own domains. There are no `?next=` parameters, or only relative paths.

## 11c. Deserialisation
- JSON only (Jackson). No Java serialisation, no XML input. If XML is ever needed, disable external entities.

## 11d. Bots and spam
- **Email must be verified before applying** to a course or creating a provider.
- A bot check (Cloudflare Turnstile) on web sign-up and password reset, at least once traffic grows.
- Limit emails per **recipient** as well as per sender, so the app can't be used to flood someone's inbox.

## 12. Errors, headers, exposed endpoints
- Global exception handler → `ProblemDetail` responses. **No stack traces, SQL or internal messages** in responses.
- Spring Security default headers stay on: HSTS, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`.
- Plus `Referrer-Policy: strict-origin-when-cross-origin`. The web app adds the CSP and `Permissions-Policy` from attack-defense-checklist Part C.
- HTTPS only (Render provides TLS). HTTP redirects to HTTPS.
- The database is reached over TLS and isn't open to the whole internet (Supabase network restrictions / IP allow-list where possible).
- `.env`, `.git`, backups and source maps are never served.
- Actuator: only `/actuator/health` is public. Everything else is off or protected.
- Swagger UI / OpenAPI: enabled in local and test, **disabled or protected in prod**.
- Jackson: no default typing / polymorphic deserialisation of untrusted input.

## 13. Abuse specific to this product
- Fake or spam providers: decide in phase 2 whether new providers need approval (open question #9).
- Spam applications: limits per user per day, and one active application per applicant per course.
- Contact details shown publicly (provider phone / email) can be scraped. Rate-limit public pages, and consider showing them only after login (decide later).

## 14. Dependencies and secrets
- See [dependency-vulnerability-check.md](dependency-vulnerability-check.md). Add OWASP Dependency-Check or GitHub Dependabot to CI.
- Secrets only in Render env vars. **This repo is public**, so turn on GitHub secret scanning and push protection, and run gitleaks in CI. A leaked key is rotated immediately, then removed from history.
- Check exact package names before adding them (typosquatting). Commit the lock / wrapper files.

## 15. Logging and monitoring
- No personal data (names, birth dates, height / weight, phones) or tokens in logs.
- Log security events: failed logins, 401 / 403 / 429 spikes, provider actions on applications (audit trail).

## Manual tests per release
- [ ] Call protected endpoints with no token, an expired token, and a token from another account.
- [ ] Change ids in URLs to another user's / provider's objects → must be 403/404.
- [ ] Send `role`, `status`, `providerId` in request bodies → must be ignored or rejected.
- [ ] Send `' OR 1=1 --` and similar in search text and filters → no error, no extra data.
- [ ] Send `sort=password` or other non-allow-listed sort fields → 400.
- [ ] Save `<script>alert(1)</script>` and `javascript:alert(1)` as a description / website → stored as text, never executed in the web app.
- [ ] Upload an SVG, a huge file, or a renamed `.exe` as an image → rejected.
- [ ] Send very long strings and huge page sizes → 400.
- [ ] Check that error responses contain no stack trace.
- [ ] Hit login, sign-up and application submit in a loop → `429` arrives.
- [ ] Open `/.env`, `/.git/config`, `/swagger-ui`, `/actuator/env` on the test host → nothing exposed (docs only where we decided).
- [ ] OWASP ZAP baseline scan against the **test** environment (never prod, never someone else's host).
- [ ] Dependency audit and a secret scan pass.
