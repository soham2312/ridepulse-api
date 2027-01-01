# RidePulse API (`ridepulse-api`)

Spring Boot 3 (Java 21) backend for **RidePulse**, connected to **Supabase PostgreSQL** with **Liquibase** database migrations.

## Local Setup

1. Install Java 21 and Maven (`brew install openjdk@21 maven`).
2. Copy `.env.example` to `.env` and fill in your Supabase PostgreSQL connection string & password.
3. Start the server (Liquibase runs pending changesets automatically on startup):
   ```bash
   mvn spring-boot:run
   ```
4. Check health:
   ```bash
   curl http://localhost:8080/api/health
   ```

## Database Migrations (Liquibase)

All Supabase schema changes are managed as versioned Liquibase changesets:

* **Master changelog:** `src/main/resources/db/changelog/db.changelog-master.yaml`
* **Changesets:** `src/main/resources/db/changelog/changes/`

To add a new change:
1. Create a new file (e.g. `src/main/resources/db/changelog/changes/002-add-ride-notes.yaml`) with `changeSet` entries (including `rollback`).
2. Register it in `src/main/resources/db/changelog/db.changelog-master.yaml`:
   ```yaml
   databaseChangeLog:
     - include:
         file: db/changelog/changes/001-initial-schema.yaml
     - include:
         file: db/changelog/changes/002-add-ride-notes.yaml
   ```

Set `LIQUIBASE_ENABLED=false` if you need to skip automatic migrations on startup.

## Deployment

Includes a `Dockerfile` for one-click deployment on **Render**, **Railway**, or **Fly.io**.
Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `LIQUIBASE_ENABLED`, and `FRONTEND_URL` in your host's environment variables.
