# Courseman API

Courseman is a platform that connects families and students with course providers (sports, art, music, crafts & hobbies, and education/tutoring): users (students and their families) search, compare and apply, and providers (clubs, schools, individual coaches) publish their courses. This repository is the backend API that serves the iOS, Android and web clients. It is a Spring Boot application on PostgreSQL + PostGIS.

**New here? Start with [docs/STATUS.md](docs/STATUS.md)**: project status and how to get set up.

## Requirements

- Java 21
- Maven (use the included wrapper: `./mvnw`, or `mvnw.cmd` on Windows)
- A PostgreSQL database with PostGIS and citext (we use Neon, see docs/setup/neon.md)

## Build

```
./mvnw -DskipTests package
```

## Settings (environment variables)

Copy `.env.example` to `.env` for local use. The `.env` file is git-ignored.

| Variable | Meaning |
|---|---|
| `DB_URL` | JDBC URL of the database, e.g. `jdbc:postgresql://localhost:5432/courseman` |
| `DB_USERNAME` | Database user |
| `DB_PASSWORD` | Database password |

## Documentation

Product and design docs live in [docs/](docs/). The data model is in [docs/12-data-model.md](docs/12-data-model.md).

## API docs (Swagger)

With the `local` profile the app serves Swagger UI at http://localhost:8080/swagger-ui/index.html (OpenAPI JSON at `/v3/api-docs`). It is switched off in every other profile, prod included. Details: [docs/13-auth.md](docs/13-auth.md#api-docs-swagger).
