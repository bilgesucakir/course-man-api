# Setup: Neon test database

How to create the **test** database (`courseman-test`) on Neon. Prod is created the same way later, on the **Launch** plan. Facts checked 2026-11-29; dashboard screens change, so items marked **(check)** may look slightly different. (Neon's console may show its Postgres as "Lakebase Postgres". It's the same product.)

> **Never paste the database password or connection string into chat, an issue, a commit or any file in this repo.** It goes into your password manager and your local `.env` (git-ignored) only.

## 1. Create the project (owner does this)

1. Sign in at neon.com (GitHub sign-in is fine). Stay on the **Free** plan for test. Launch is for prod, later.
2. **Create project:**
   - Name: `courseman-test`
   - Postgres version: the newest offered (17 or later)
   - Region: **AWS Europe (Frankfurt)** **(check it's in the list)**. It's the closest to Turkey, and the Render API will run in Frankfurt too. The region can't be changed later.
3. Neon creates a default database (`neondb`) and an owner role (`neondb_owner`). We'll use them for test.
4. We won't use the "Backend" extras (Auth, Object Storage, Functions). Leave them off.

## 2. Connection string for Spring Boot

Neon shows two hostnames under **Connect** **(check)**:

| | Host looks like | Use it? |
|---|---|---|
| **Direct** | `ep-xxxx.eu-central-1.aws.neon.tech` | ✅ **Use this** for the API and for Flyway migrations. Spring Boot already pools connections itself (HikariCP, kept small), and the direct connection supports everything Hibernate and Flyway do. |
| Pooled | `ep-xxxx-pooler.eu-central-1.aws.neon.tech` | Only if we ever run out of connections. It's PgBouncer in transaction mode. |

Convert what Neon shows into **JDBC** form for our `.env`:

```
DB_URL=jdbc:postgresql://ep-xxxx.eu-central-1.aws.neon.tech/neondb?sslmode=require
DB_USERNAME=neondb_owner
DB_PASSWORD=<from your password manager>
```

Put these three lines in a **`.env` file in the repo root**. It's git-ignored. **Don't send them to Claude.**

## 3. Schema and extensions (done by our first Flyway migration)

- Our tables go in their own schema **`courseman`** (`create schema if not exists courseman`), not `public`. That keeps them apart from extension objects and makes roles and grants simpler.
- `create extension if not exists postgis;` and `create extension if not exists citext;`. Both are officially supported on Neon. They live in `public`. The app's search path is `courseman, public`.
- Nothing to click for this. The migration does it.

## 4. Roles (least privilege, together with the first migrations)

| Role | Used by | Rights |
|---|---|---|
| `neondb_owner` | Flyway migrations | Owner of the database |
| `courseman_app` (we create it) | The running API | `SELECT, INSERT, UPDATE, DELETE` on `courseman` tables. No DDL. On `activity_log` only `INSERT, SELECT, DELETE` (doc 11) |

The role is created in the Neon console (Roles) or with SQL. You choose its password. Until then, test can use `neondb_owner` for both.

## 5. Free plan behaviour to know

- **Sleeps after 5 minutes idle** and **wakes automatically** on the next connection. The first query after a pause takes a little longer. That's fine for test.
- 100 compute-hours a month per project, about 0.5–1 GB storage, 5 GB egress. Plenty for fake test data. Over the storage limit, writes stop; Free never bills.
- **Branching:** Neon can make an instant copy ("branch") of the database. Handy for trying a migration on a copy before running it on test.

## 6. Prod later (Launch plan)

- Same steps, project `courseman-prod`, region Frankfurt, on **Launch** (usage-based: ~$0.106 per CU-hour, $0.35 per GB-month).
- Decide whether to keep **scale-to-zero** on (cheaper, short wake-up delay) or off (always fast, ~$20+/month at the smallest size). See the cost table in doc 08.
- Set a **spending limit / alert** in the Neon billing settings **(check)**, so a bug can't become a bill.

## 7. What Claude needs from you

Nothing secret. Just tell Claude when:
- the project exists (and the region), and
- your `.env` is filled in.

## Sources
- Neon pricing: https://neon.com/pricing
- Free plan limits: https://neon.com/faqs/free-plan-limits-and-quotas
- Connection pooling (pooled host, PgBouncer transaction mode): https://neon.com/docs/connect/connection-pooling
- PgBouncer prepared statements on Neon: https://neon.com/blog/pgbouncer-the-one-with-prepared-statements
- Postgres extensions on Neon: https://neon.com/docs/extensions/pg-extensions
