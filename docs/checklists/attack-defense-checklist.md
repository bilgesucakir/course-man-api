---
domain: backend
part: checklists
summary: Common attacks on a web app or API, and how to guard against each (rate limits, injection, XSS, CSRF, abuse)
adapt: Delete sections for parts the project does not have (no uploads, no browser front end, no LLM). Set the numbers in section 3 to the project's real traffic.
---

# Attacks and defenses checklist

For a web app or mobile app with an API and a database. Part A lists the attacks; Part B gives the defenses for each. Login, token and password-reset details are in [`login-security-checklist.md`](login-security-checklist.md) and are only linked here. It is a review aid, not a guarantee.

## Part A: attacks to plan for

| # | Attack | What the attacker does | What it costs you |
|---|---|---|---|
| 1 | SQL injection | Puts SQL into an input that is pasted into a query | Data read, changed or deleted; login bypass |
| 2 | NoSQL injection | Sends an object such as `{"$ne": null}` where a string is expected (MongoDB) | Login bypass, data leak |
| 3 | Command and path injection | Puts shell syntax or `../` into a value used in a command or file path | Server takeover, files read |
| 4 | Cross-site scripting (XSS) | Gets their script to run in another user's browser | Session theft, actions as the victim |
| 5 | Cross-site request forgery (CSRF) | Makes a logged-in victim's browser send a request to your site | Actions as the victim |
| 6 | Brute force and credential stuffing | Tries many passwords, or leaked email/password pairs | Accounts taken over |
| 7 | Broken access control (IDOR) | Changes an id in the URL or body to reach someone else's data | Data leak |
| 8 | Mass assignment | Sends extra fields (`role`, `isVerified`, `price`) the server saves blindly | Privilege escalation |
| 9 | Denial of service | Floods requests, sends huge bodies, slow connections, expensive queries, regexes that never finish | Site down, big bill |
| 10 | Bot abuse and spam | Fake sign-ups, spam content, scraping, sending your emails or SMS to victims | Bill, blacklisted email domain, bad data |
| 11 | Server-side request forgery (SSRF) | Gives a URL that your server fetches, pointing at internal addresses | Cloud credentials and internal services exposed |
| 12 | Malicious file upload | Uploads a script, an oversized file, or an HTML/SVG file with script | Code run, XSS, storage bill |
| 13 | Clickjacking | Loads your page in a hidden frame and tricks clicks | Actions as the victim |
| 14 | Open redirect | Uses your `?next=` parameter to send users to a phishing site | Phishing that looks like you |
| 15 | Information leaks | Reads stack traces, debug pages, verbose errors, public docs, `.git` or `.env` | Helps every other attack |
| 16 | Secrets leak | Finds keys in the repo, its history, the app bundle or logs | Full access to paid services and data |
| 17 | Supply chain | A dependency (or a typo-named one) carries malicious or vulnerable code | Anything |
| 18 | Eavesdropping (man in the middle) | Reads or changes traffic on an untrusted network | Tokens and data stolen |
| 19 | Unsafe deserialization and XML | Sends crafted pickled/serialized objects or XML with external entities | Code run, files read |
| 20 | Prompt injection (apps that use an LLM) | Hides instructions in content the model reads | Model leaks data or calls tools it should not |

## Part B: defenses

### 1–3. Injection (SQL, NoSQL, command, path)

- [ ] **Never build a query with string concatenation or f-strings.** Use parameterized queries or the ORM's query builder (`WHERE email = $1`, not `WHERE email = '` + email + `'`).
- [ ] Raw SQL, where unavoidable, still uses bound parameters. Table and column names cannot be parameters: pick them from a fixed allowlist.
- [ ] MongoDB: validate the **type** of every input (a string must be a string, not an object). Reject keys starting with `$` or containing `.` in user input, or use a sanitizer. Avoid `$where` and server-side JavaScript.
- [ ] Validate all input with a schema (Pydantic, Zod, Joi): type, length, format, allowed values. Reject unknown fields.
- [ ] The database user the app connects with has only the rights it needs (no DROP, no admin).
- [ ] No shell commands built from user input. If needed, pass arguments as a list (`subprocess.run([...])`, never `shell=True`).
- [ ] File paths: generate the name on the server; if a user value is used, resolve the path and check it is still inside the allowed folder.

### 4. Cross-site scripting (XSS)

- [ ] Let the framework escape output (React, Vue, SwiftUI templates do this). Search for the escape hatches: `dangerouslySetInnerHTML`, `v-html`, `innerHTML`, `| safe`.
- [ ] If users may enter rich text or Markdown, sanitize the HTML with a maintained library (DOMPurify) on the way out.
- [ ] Content Security Policy header: at least `default-src 'self'`, no `unsafe-inline` for scripts where you can avoid it.
- [ ] Tokens in `HttpOnly`, `Secure` cookies, not in `localStorage`, so a script cannot read them (for browser apps).
- [ ] Links from users: allow only `http:` and `https:` (block `javascript:`).

### 5. Cross-site request forgery (CSRF)

- [ ] Cookies set `SameSite=Lax` or `Strict`.
- [ ] If auth is in cookies, state-changing requests need a CSRF token or a custom header the browser will not add cross-site.
- [ ] No state changes on `GET`.
- [ ] Token in an `Authorization` header (mobile apps, most APIs) is not exposed to CSRF; cookies are.

### 6–8. Brute force, access control, mass assignment

- [ ] Follow [`login-security-checklist.md`](login-security-checklist.md) sections 1–6 (rate limits per account and per IP, same answer and timing for unknown emails, token rules, ownership checks, server-side roles).
- [ ] Check every endpoint that takes an id: the object belongs to the caller, or the caller is an admin. Prefer random ids (UUID) over counting numbers, but never rely on that alone.
- [ ] Input models list the fields a client may set; everything else is ignored or rejected. Separate models for "create", "update" and "admin update".

### 9. Denial of service and rate limiting

Rate limits in layers, cheapest first:

| Layer | Where | Example starting values (tune to real traffic) |
|---|---|---|
| Edge | CDN / proxy (Cloudflare rate-limit rules, WAF) | Per IP across the whole site, e.g. 300 requests per minute |
| Global per IP | API middleware, in memory or Redis | e.g. 100 requests per minute |
| Per route | Expensive or sensitive endpoints | Login 5/min per account and 20/min per IP; sign-up 3/hour per IP; password reset 3/hour per account; search 30/min |
| Per user | Authenticated routes | e.g. 1000 requests per hour per user |
| Per action that costs money | Emails, SMS, LLM calls, uploads | Daily cap per user **and** a global daily cap for the whole app |

- [ ] Return `429 Too Many Requests` with a `Retry-After` header.
- [ ] Use the real client IP only from your own proxy's header (see the login checklist, section 3).
- [ ] Counters shared across instances (Redis) once there is more than one instance.
- [ ] Request body size limit (e.g. 1 MB for JSON; separate larger limit for uploads).
- [ ] Timeouts: request, database query, outgoing HTTP calls. No call without a timeout.
- [ ] Pagination with a maximum page size on every list endpoint; no "return everything".
- [ ] Indexes for every query the API runs; check slow-query logs.
- [ ] Regexes on user input: avoid nested quantifiers (`(a+)+`), cap input length first, or use a linear-time engine (RE2).
- [ ] Concurrency cap on expensive work (password hashing, image processing, LLM calls).
- [ ] Spending caps and billing alerts on every paid service.

### 10. Bot abuse and spam

- [ ] CAPTCHA or a bot check (Cloudflare Turnstile, hCaptcha) on sign-up, contact forms and password reset, at least once traffic grows.
- [ ] Verify email before the account can post or send anything.
- [ ] Limit outgoing emails/SMS per recipient as well as per sender, so your service cannot be used to flood a victim.
- [ ] Block disposable email domains if spam sign-ups become a problem.
- [ ] Watch for scraping: per-user and per-IP limits on list and search endpoints.

### 11. Server-side request forgery (SSRF)

- [ ] Avoid fetching URLs that users give. If needed: allow only `https`, resolve the host and block private, loopback and link-local addresses (`10.*`, `172.16–31.*`, `192.168.*`, `127.*`, `169.254.*`, `::1`), and check again after redirects (or turn redirects off).
- [ ] Prefer an allowlist of hosts.

### 12. File uploads

- [ ] Size limit, and an allowlist of types checked by content (magic bytes), not by extension or the client's `Content-Type`.
- [ ] Store with a random server-generated name, outside the web root, ideally in object storage (R2, S3).
- [ ] Serve with the correct `Content-Type`, `X-Content-Type-Options: nosniff`, and `Content-Disposition: attachment` for anything that is not an image. Do not serve user SVG or HTML from your main domain.
- [ ] Re-encode images (this also strips location metadata).
- [ ] Per-user storage quota.

### 13–14. Clickjacking and open redirect

- [ ] `Content-Security-Policy: frame-ancestors 'none'` (or `X-Frame-Options: DENY`).
- [ ] Redirect targets: only relative paths, or hosts on an allowlist.

### 15–16. Information leaks and secrets

- [ ] Production returns generic error messages; details go to the logs with a request id.
- [ ] Debug mode off on real hosts; the server refuses to start with debug on and a real database.
- [ ] API docs and admin panels: public only if you decided so.
- [ ] `.git`, `.env`, backups and source maps are not served.
- [ ] Secrets only in environment variables or a secret manager. Scan the repo and its history (gitleaks, GitHub secret scanning). Nothing secret in a mobile app or front-end bundle: anyone can read it.
- [ ] Logs never contain passwords, tokens, full card numbers or reset codes.
- [ ] Rotate a key at once if it leaked, then remove it from history.

### 17. Supply chain

- [ ] Follow [`dependency-vulnerability-check.md`](dependency-vulnerability-check.md) before adding a library.
- [ ] Lock files committed; Dependabot or `npm audit` / `pip-audit` in CI.
- [ ] Check the exact package name before installing (typosquatting).

### 18. Transport

- [ ] HTTPS everywhere; HTTP redirects to HTTPS.
- [ ] `Strict-Transport-Security` header (HSTS) once HTTPS is stable.
- [ ] Database and internal services: TLS, and not reachable from the internet (IP allowlist or private network).

### 19. Deserialization and XML

- [ ] Never unpickle or deserialize untrusted data (`pickle`, Java serialization, `yaml.load` without the safe loader). Use JSON.
- [ ] XML parsers with external entities turned off (`defusedxml` in Python).

### 20. Prompt injection (apps that use an LLM)

- [ ] Treat model output as untrusted input: validate it before using it in a query, command, URL or HTML.
- [ ] Give the model only the tools and data the current user may access; check permissions in code, not in the prompt.
- [ ] Ask the user to confirm before the model takes any action that sends, deletes or pays.
- [ ] Per-user rate limit and a global spending cap on model calls.

## Part C: headers to set (summary)

```
Content-Security-Policy: default-src 'self'; frame-ancestors 'none'
Strict-Transport-Security: max-age=31536000; includeSubDomains
X-Content-Type-Options: nosniff
Referrer-Policy: strict-origin-when-cross-origin
Permissions-Policy: camera=(), microphone=(), geolocation=()
```

Adjust the CSP to the scripts, fonts and APIs the site really loads. Check with securityheaders.com or the browser console.

## Part D: tests worth running before release

- [ ] Put `' OR 1=1 --` and `{"$ne": null}` into every input, including login; expect a validation error, never data.
- [ ] Put `<script>alert(1)</script>` and `<img src=x onerror=alert(1)>` into every text field that is shown again.
- [ ] Change ids in URLs and bodies to another test user's ids.
- [ ] Send extra fields (`role: "admin"`) on sign-up and profile update.
- [ ] Send a 50 MB body, a 10,000-character string, and `limit=100000` on list endpoints.
- [ ] Hit login and sign-up in a loop and confirm `429` arrives.
- [ ] Open `/.env`, `/.git/config`, `/docs`, `/admin` on the live host.
- [ ] Run a scanner against a **staging** copy you own (OWASP ZAP baseline scan).
- [ ] Run `npm audit` / `pip-audit` and a secret scan.
