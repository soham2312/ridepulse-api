# RidePulse API (`ridepulse-api`)

Spring Boot 3 (Java 21) backend for **RidePulse**, connected to **Supabase PostgreSQL**.

## Local Setup

1. Install Java 21 and Maven (`brew install openjdk@21 maven`).
2. Copy `.env.example` to `.env` and fill in your Supabase PostgreSQL connection string & password.
3. Run the initial schema in `supabase/schema.sql` inside your Supabase SQL Editor.
4. Start the server:
   ```bash
   mvn spring-boot:run
   ```
5. Check health:
   ```bash
   curl http://localhost:8080/api/health
   ```

## Deployment

Includes a `Dockerfile` for one-click deployment on **Render**, **Railway**, or **Fly.io**.
Set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, and `FRONTEND_URL` in your host's environment variables.
