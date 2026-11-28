# Expense Tracker

An expense manager where you can create an account, track expenses by category, set monthly budgets, view a dashboard, and receive budget alerts.

[Read the AI working journal](AI-JOURNAL.md)

## Tech stack

| Part | Technology | Purpose |
| --- | --- | --- |
| Frontend | Angular 22, TypeScript 6, Tailwind CSS 4 | User interface |
| Frontend tooling | Bun 1.4 | Install dependencies and run builds |
| Backend | Java 25, Spring Boot 4.2, Maven | REST API and application logic |
| Security | Spring Security, JWT | Sign in and protect user data |
| Database | PostgreSQL 18, Spring Data JPA, Flyway | Store data and manage schema changes |
| Messaging | Kafka 4.4 | Process budget alerts |
| Local stack | Docker Compose | Run services |

## Quick start with Docker

Run these commands from the project root. You need Docker with Docker Compose installed and running.

1. Create your local environment file:

   ```bash
   cp .env.example .env
   ```

   Edit `.env` and choose a local PostgreSQL password and a random `APP_JWT_SECRET` of at least 32 characters. Git ignores this file.

2. Build and start the app:

   ```bash
   ./dev.sh rebuild
   ```

3. Open the frontend at <http://localhost:14200> and register an account.

Docker runs the frontend, backend, PostgreSQL, and Kafka. The database is created when PostgreSQL first starts; Spring runs Flyway migrations to create the tables. You do not need to create tables manually.

| Service | Local address |
| --- | --- |
| Frontend | <http://localhost:14200> |
| Backend API | <http://localhost:18081/api/v1> |
| API documentation | <http://localhost:18081/swagger-ui/index.html> |
| PostgreSQL | `localhost:5433` |
| Kafka | `localhost:9092` |

The backend root URL is an API, not a webpage. Use the frontend URL above or open Swagger UI to explore the API.

## Quick walkthrough

1. Register an account. Five starter categories are created for you.
2. Add an expense under **Expenses**. Search or sort the list to find it.
3. Add an overall or category budget under **Budgets**.
4. Open **Dashboard** to see the monthly total, six-month trend and budget progress.
5. Open **Notifications** after spending reaches 80% or 100% of a budget. Alerts may take a few seconds because Kafka processes them after the expense is saved.

## Everyday commands

Run these from the project root:

```bash
./dev.sh up             # start existing containers
./dev.sh rebuild        # rebuild images after code changes
./dev.sh status         # show container status and ports
./dev.sh check          # check frontend and backend HTTP responses
./dev.sh logs backend   # follow backend logs (Ctrl+C to stop viewing)
./dev.sh down           # stop containers; keep database data
```

To inspect the database, open PostgreSQL's command line:

```bash
docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Inside `psql`, use `\dt` to list tables and `\q` to exit. `./dev.sh down` keeps the named PostgreSQL volume.

## Verification

With PostgreSQL running and `.env` loaded, run backend tests:

```bash
set -a; source .env; set +a
(cd backend && ./mvnw verify)
(cd frontend && bun install --frozen-lockfile && bun run build)
python3 ver/compare_openapi.py
```

The Python API smoke test and Playwright browser test create isolated test accounts. The commands below use your local database and leave those accounts there; CI uses disposable data:

```bash
python3 ver/compare_openapi.py && python3 ver/validate_docs.py && python3 ver/exercise_expense_api.py --allow-write
(cd frontend && bun run test:e2e)
```

GitHub Actions runs backend tests, the Angular build, contract checks, API smoke checks and a browser journey on push or pull request. It does not deploy the app.

## Design and operations

- [Expense data and API](docs/expense-data-and-api.md)
- [Spring API](docs/spring-api.md)
- [Spending insights](docs/spending-insights.md)
- [Angular app](docs/angular-app.md)
- [App flow](docs/app-flow.md)
- [Quality checks](docs/quality-checks.md)
- [Local hosting and CI](docs/LOCAL-HOSTING-AND-CI.md), [runbook](docs/RUNBOOK.md) and [UI design](docs/ui.md)
- [API contract](api/openapi.json) and [request examples](api/examples.md)


