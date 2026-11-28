# Expense Tracker local setup

This guide is based on [the project requirements](expensetracker.md). Work in the existing `/home/Aizad/Desktop/expense-tracker-spring` folder. The requirements propose pnpm, but this project will use **Bun** for the Angular frontend. Do not create another project folder.

The aim of setup is to run PostgreSQL in Docker, Spring Boot locally on port 8080, and Angular locally on port 4200. Kafka, authentication, expenses, and other application features come after this foundation works.

## What was checked on this machine

| Tool or service | Result |
|---|---|
| Java | OpenJDK 25.0.4.1 |
| Node.js | 26.10.0 |
| Bun | 1.4.2 |
| Git | 2.56.0 |
| Docker | 29.9.1; engine running |
| Docker Compose | 5.6.0 |
| PostgreSQL on `localhost:5432` | Already accepting connections |
| Ports 8080 and 4200 | No listeners found when checked |
| Git repository | Not initialized; `.git` exists but is empty and read-only to this agent |

Java 25 is supported by [Spring Boot 4](https://docs.spring.io/spring-boot/system-requirements.html). Node 26 is supported by [Angular 22](https://angular.dev/reference/versions). Keep Node installed even though Bun manages frontend packages: the Angular CLI uses Node.

Because port **5432 is occupied**, this guide publishes the project's Docker PostgreSQL on **localhost:5433**. The database still listens on port 5432 *inside* its container.

## 1. Prepare Git and the root folder

In your own terminal:

```bash
cd /home/Aizad/Desktop/expense-tracker-spring
git status
```

If it says `not a git repository`, run `git init` in this folder. An empty `.git` directory is already present. If `git init` reports a permission error, inspect its permissions before changing it; do not remove any existing repository history. When initialization succeeds, `git status` should show a branch and the untracked `DOCS/` files.

Create `.gitignore` in the repository root with at least:

```gitignore
.env
.idea/
.vscode/
backend/target/
frontend/node_modules/
frontend/dist/
frontend/.angular/
```

Use one repository containing `DOCS/`, `backend/`, `frontend/`, and `compose.yaml`. Commit the Maven Wrapper and `frontend/bun.lock` when generated. Never commit `.env` or `node_modules`.

## 2. Configure PostgreSQL in Docker

Create `compose.yaml` in the repository root:

```yaml
services:
  postgres:
    image: postgres:18
    environment:
      POSTGRES_DB: ${POSTGRES_DB}
      POSTGRES_USER: ${POSTGRES_USER}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD}
    ports:
      - "127.0.0.1:5433:5432"
    volumes:
      - postgres_data:/var/lib/postgresql
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U \"$${POSTGRES_USER}\" -d \"$${POSTGRES_DB}\""]
      interval: 5s
      timeout: 3s
      retries: 10

volumes:
  postgres_data:
```

For the official PostgreSQL **18** image, mount the volume at `/var/lib/postgresql`; its volume location changed from earlier releases. See the [PostgreSQL image notes](https://hub.docker.com/_/postgres).

Create `.env.example` in the root:

```dotenv
POSTGRES_DB=expense_tracker
POSTGRES_USER=expense_app
POSTGRES_PASSWORD=replace-with-a-local-password
```

Copy it to `.env`, then replace the sample password with your own local password:

```bash
cp .env.example .env
docker compose up -d postgres
docker compose ps
docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT 1;"'
```

Expected result: `postgres` becomes **healthy**, and the SQL query returns `1`. Docker Compose reads `.env` automatically. The named volume keeps database data when you run `docker compose down`; `docker compose down -v` also deletes that data.

If port 5433 becomes occupied, choose another free **host** port on the left side of the mapping and use the same port in Spring's JDBC URL below. Do not change the container's port 5432.

## 3. Generate the Spring Boot backend

At [Spring Initializr](https://start.spring.io/), choose the following settings:

| Setting | Value |
|---|---|
| Project | Maven |
| Language | Java |
| Spring Boot | Stable 4.x release; avoid snapshot or milestone |
| Group | `com.expensetracker` |
| Artifact | `expense-tracker` |
| Package name | `com.expensetracker` |
| Packaging | Jar |
| Java | 25 |
| Configuration | YAML |

Select **Spring Web MVC**, **Spring Data JPA**, **PostgreSQL Driver**, **Validation**, and **Flyway Migration**. Generate the ZIP. Extract the ZIP's *contents* into `backend/`, so `backend/pom.xml`, `backend/mvnw`, and `backend/src/` exist. Keep `.mvn/`, `mvnw`, and `mvnw.cmd`; the Maven Wrapper means you do not need a global Maven installation.

Check `backend/pom.xml` for `org.flywaydb:flyway-database-postgresql`. Add that dependency without a version if it is missing. Spring Boot's [Flyway documentation](https://docs.spring.io/spring-boot/how-to/data-initialization.html) specifies this PostgreSQL module.

Verify the wrapper and JDK:

```bash
cd backend
./mvnw -version
cd ..
```

The first wrapper run may download Maven. Do the Spring tests after the database connection is configured, because a generated application context test can require the database.

## 4. Connect Spring Boot to the database

In `backend/src/main/resources/application.yml` (or the generated `application.yaml`), configure:

```yaml
spring:
  application:
    name: expense-tracker
  datasource:
    url: jdbc:postgresql://localhost:5433/${POSTGRES_DB}
    username: ${POSTGRES_USER}
    password: ${POSTGRES_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: validate
    open-in-view: false
```

Load the local database variables into the terminal that runs Spring. Run `source .env` from the **repository root**, then change into `backend/`:

```bash
set -a
source .env
set +a
cd backend
./mvnw spring-boot:run
```

Expected result: Spring starts successfully and Tomcat listens on port 8080. A `404` at `http://localhost:8080/` is normal before an API endpoint exists. Stop the server with `Ctrl+C`, then run `./mvnw test` in the same terminal while PostgreSQL is still running.

Put SQL migrations in `backend/src/main/resources/db/migration/` with names such as `V1__create_users.sql`. Create the first migration when implementing the first real tables. Flyway should own schema changes; avoid Hibernate `ddl-auto: update` or `create`. See [Spring Boot database initialization](https://docs.spring.io/spring-boot/how-to/data-initialization.html).

If Spring cannot connect, check `docker compose ps`, the `.env` values loaded into the Spring terminal, and port **5433** in the JDBC URL.

## 5. Generate Angular with Bun

From the repository root:

```bash
bunx --package @angular/cli@22 ng new frontend --routing --standalone --strict --ssr=false --skip-git --package-manager=bun --style=css
cd frontend
bun run start
```

Expected result: the Angular starter page opens at `http://localhost:4200/`. Stop the server with `Ctrl+C`. Use `bun.lock`, not the requirements document's `pnpm-lock.yaml`. Angular's CLI [supports Bun](https://angular.dev/cli/new), and [Bun documents the `bunx --package` form](https://bun.com/docs/pm/bunx).

Add Tailwind from `frontend/`:

```bash
bunx ng add tailwindcss
bun run start
```

Follow the CLI prompts and confirm Angular still opens. The [Angular Tailwind guide](https://angular.dev/guide/tailwind) describes what the command configures. Stop the server with `Ctrl+C`.

## 6. Connect Angular to Spring during development

After the backend has its first `/api/v1/...` endpoint, create `frontend/src/proxy.conf.json`:

```json
{
  "/api/**": {
    "target": "http://localhost:8080",
    "secure": false
  }
}
```

Change the `start` script in `frontend/package.json` to `ng serve --proxy-config src/proxy.conf.json`. Restart `bun run start`. Angular should call relative URLs such as `/api/v1/expenses`; its development server will forward them to Spring. The [Angular proxy guide](https://angular.dev/tools/cli/serve#proxying-to-a-backend-server) explains the path matching.

The proxy is proven when an existing backend endpoint works through `http://localhost:4200/api/v1/...`. A `404` before any endpoint exists is expected and cannot verify the proxy.

## 7. Final setup checks and daily commands

Before feature work, confirm all of these:

- `git status` works in the repository root.
- `docker compose ps` shows a healthy PostgreSQL container.
- The `SELECT 1` database check succeeds.
- `./mvnw test` succeeds from `backend/` with the environment loaded.
- `bun run start` serves Angular on port 4200.
- `bun run build` succeeds from `frontend/`.
- `.env` is ignored by Git; `bun.lock` and the Maven Wrapper are ready to commit.

For normal development, use three terminals:

```text
Terminal 1, repository root: docker compose up -d postgres
Terminal 2, repository root: set -a; source .env; set +a; cd backend; ./mvnw spring-boot:run
Terminal 3, frontend/:     bun run start
```

Stop Spring and Angular with `Ctrl+C`. From the repository root, `docker compose down` stops PostgreSQL without deleting its named volume.

## After setup

Follow the roadmap in [expensetracker.md](expensetracker.md): database migrations and core API first, then authentication and ownership before personal data is exposed, then budgets and dashboard. Add Kafka when building notifications. Add a Spring Boot 4 compatible Springdoc dependency when documenting actual APIs. Later, CI should run Maven verification and Bun's locked dependency install plus build; tests that need PostgreSQL will need a database service or test profile.
