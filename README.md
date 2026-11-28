# Expense Tracker

Personal expense manager built with Spring Boot 4, Angular 22, PostgreSQL 18, and Kafka 4.4. See [project requirements](DOCS/expensetracker.md) and [setup guide](DOCS/setup.md).

## Run locally

Requires Java 25, Node 26, Bun 1.4, and Docker Compose. Copy `.env.example` to `.env`, choose a local database password, and generate a random `APP_JWT_SECRET` of at least 32 characters. `.env` is ignored by Git.

For the full Docker stack, use the root helper script:

```bash
./dev.sh up       # start all four services
./dev.sh status   # inspect containers and ports
./dev.sh check    # check the frontend and backend over HTTP
./dev.sh logs backend
./dev.sh rebuild  # rebuild after code changes
./dev.sh down     # stop containers; keep database data
```

The script defaults to host ports 14200 for the frontend and 18081 for the backend to avoid the local development ports already in use. Override them for one command, for example `BACKEND_PORT=8080 FRONTEND_PORT=4200 ./dev.sh up`, when those ports are free. The database remains on host port 5433.

For editing Spring and Angular locally while Docker runs only PostgreSQL and Kafka:

```bash
docker compose up -d --wait postgres kafka
```

In a second terminal, from the repository root:

```bash
set -a
source .env
set +a
cd backend
./mvnw spring-boot:run
```

In a third terminal:

```bash
cd frontend
bun install --frozen-lockfile
bun run start
```

Open <http://localhost:4200>. Spring serves REST at <http://localhost:8080/api/v1> and Swagger UI at <http://localhost:8080/swagger-ui/index.html>. PostgreSQL is published on localhost port 5433 because port 5432 was occupied on the development machine. Angular forwards `/api/**` to Spring. Set `APP_KAFKA_ENABLED=true` in `.env` to process budget alerts; keep it false if developing without Kafka.

Alternatively, after stopping the local Spring and Angular processes, run the whole stack with `docker compose up --build -d --wait` and open <http://localhost:4200>.
If ports 8080 or 4200 are already in use, set `BACKEND_PORT` and `FRONTEND_PORT` for the Compose command, for example `BACKEND_PORT=18081 FRONTEND_PORT=14200 docker compose up --build -d --wait`.

## API and data rules

- Register with `POST /api/v1/auth/register`, then pass the returned JWT as `Authorization: Bearer <token>` to protected endpoints.
- Expense amounts are positive MYR values stored as PostgreSQL `NUMERIC(19,2)` and Java `BigDecimal`.
- Every data query scopes records to the JWT's user ID. A database foreign key also requires each expense and scoped budget to reference that user's category.
- Flyway owns the schema; `V1__initial_schema.sql` creates users, categories, expenses, budgets, and notifications. Hibernate validates the mapping at startup.
- Expense and budget changes publish a Kafka event after the database transaction commits. The consumer recalculates budgets and creates unique 80% and 100% alerts. An event can be lost between commit and publication; a transactional outbox is a future improvement.

## Checks

```bash
cd backend && ./mvnw verify
cd frontend && bun run build
```

Backend tests require PostgreSQL and the `.env` variables (or equivalent environment variables). The CI workflow supplies a PostgreSQL service and runs both builds. No deployment is configured.
