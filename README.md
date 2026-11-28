# Expense Tracker

An expense manager built with Spring Boot, Angular, PostgreSQL, and Kafka. You can create an account, track expenses by category, set monthly budgets, view a dashboard, and receive budget alerts.

## Quick start with Docker

Run these commands from the project root. You need Docker with Docker Compose installed and running.

1. Create your local environment file:

   ```bash
   cp .env.example .env
   ```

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





