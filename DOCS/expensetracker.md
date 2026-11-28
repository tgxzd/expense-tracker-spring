# Expense Tracker

A full-stack personal expense management application built with Spring Boot, Angular, PostgreSQL and Apache Kafka. The project is a learning exercise for enterprise application development and preparation for the Chubb Graduate Programme assessment. It is not the insurance claims application required by that assessment.

## 1. Project objectives

- Learn Java and Spring Boot through a practical backend application.
- Build an Angular frontend that communicates with REST APIs.
- Implement expense tracking, budget management and asynchronous notifications.
- Practise database migrations, automated testing, Docker and continuous integration.
- Maintain a simple, modular architecture that is easy to explain and extend.

## 2. Technology stack

| Layer | Technology | Purpose |
|---|---|---|
| Backend | Java 25 LTS | Programming language |
| Backend | Spring Boot 4.x (stable) | Application framework |
| Build | Maven / Maven Wrapper | Dependencies and builds |
| API | Spring Web MVC | REST endpoints |
| Persistence | Spring Data JPA / Hibernate | Database access and ORM |
| Validation | Jakarta Bean Validation | Input validation |
| Security | Spring Security + JWT | Authentication and authorization |
| Utilities | Lombok (optional) | Reduce repetitive code |
| Migrations | Flyway | Version-controlled database schema |
| API documentation | Springdoc OpenAPI / Swagger UI | Document and manually test APIs |
| Frontend | Angular + TypeScript | User interface |
| Styling | Tailwind CSS | UI styling |
| Frontend utilities | Angular Router, HttpClient, Signals, RxJS | Navigation, API calls and reactive state |
| Package manager | pnpm | Frontend dependencies |
| Database | PostgreSQL | Persistent relational data |
| Messaging | Apache Kafka | Asynchronous business events |
| Infrastructure | Docker / Docker Compose | Reproducible local environment |
| Version control | Git / GitHub | Source control |
| CI | GitHub Actions | Automated builds and tests |
| Testing | JUnit + Mockito | Backend unit tests |

Use mutually compatible stable versions and commit dependency lockfiles where applicable. Testcontainers is optional and excluded from the initial scope.

## 3. Architecture

Use a **monorepo** with a **modular monolith** backend, organized by business feature. Each module follows a Controller–Service–Repository pattern where appropriate. One backend deployment avoids unnecessary distributed-system complexity.

```mermaid
flowchart TD
    U[User] --> F[Angular frontend]
    F -->|REST / JSON| B[Spring Boot backend]
    B -->|JPA / Hibernate| D[(PostgreSQL)]
    B -->|Business events| K[Apache Kafka]
    K --> C[Notification consumer]
    C --> D
```

The notification consumer initially runs inside the same Spring Boot application. Docker Compose manages the local services; GitHub Actions builds and tests the repository, without deploying it publicly.

## 4. Functional requirements

| Module | Features |
|---|---|
| Authentication | Registration, login, protected endpoints |
| User | Profile and ownership of personal records |
| Expense | Create, read, update, delete, search and filter expenses |
| Category | Default and custom spending categories |
| Budget | Monthly limits, remaining amount and utilization |
| Dashboard | Monthly totals, category breakdown and recent expenses |
| Notification | Budget threshold alerts through Kafka events |

### Business rules

- Every expense belongs to a user and a category owned by that user.
- Expense amounts must be positive and use MYR for the initial version.
- Use Java `BigDecimal` and PostgreSQL `NUMERIC(19,2)` for money.
- Users may only access their own expenses, categories, budgets and notifications.
- Passwords must be securely hashed; never store plaintext passwords.
- Monthly budgets apply to a calendar month, optionally to a specific category.
- Remaining budget = budget limit minus total eligible expenses.
- Generate alerts when spending crosses 80% and 100% of the budget. Deduplicate alerts for the same budget period and threshold.
- Editing or deleting an expense must also trigger recalculation of affected budgets.

### Example: creating an expense

1. The user submits an RM50 food expense through Angular.
2. Angular sends `POST /api/v1/expenses` with the authenticated request.
3. The controller validates the request DTO.
4. The service verifies ownership and applies business rules.
5. The repository persists the expense within a database transaction.
6. After a successful commit, the application publishes an expense event to Kafka.
7. The API returns the saved expense; the frontend does not wait for notification processing.
8. A Kafka consumer recalculates the affected budget and stores an alert if required.

For the MVP, publish after commit and document the possibility of an event being lost between database commit and publication. A transactional outbox and reliable retries are future improvements. Consumers should be idempotent.

## 5. Database design

```mermaid
erDiagram
    USERS ||--o{ EXPENSES : owns
    USERS ||--o{ CATEGORIES : owns
    USERS ||--o{ BUDGETS : sets
    USERS ||--o{ NOTIFICATIONS : receives
    CATEGORIES ||--o{ EXPENSES : classifies
    CATEGORIES o|--o{ BUDGETS : scopes
```

| Table | Main fields |
|---|---|
| `users` | id, name, email, password_hash, created_at |
| `categories` | id, user_id, name, created_at |
| `expenses` | id, user_id, category_id, amount, description, expense_date, created_at, updated_at |
| `budgets` | id, user_id, category_id (nullable), month, amount, created_at |
| `notifications` | id, user_id, budget_id, threshold, message, is_read, created_at |

Use primary and foreign keys, unique email addresses, positive amount constraints, and indexes on frequently queried ownership and date fields. Enforce uniqueness of monthly budgets per user and scope, including the nullable category case. Use Flyway migrations rather than automatic schema updates.

## 6. REST API

Base path: `/api/v1`. JSON request and response bodies; use appropriate HTTP status codes and consistent validation errors.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/auth/register` | Register user |
| POST | `/auth/login` | Authenticate user |
| GET | `/expenses` | List/filter expenses |
| POST | `/expenses` | Create expense |
| GET | `/expenses/{id}` | Get expense |
| PUT | `/expenses/{id}` | Update expense |
| DELETE | `/expenses/{id}` | Delete expense |
| GET | `/categories` | List categories |
| POST | `/categories` | Create category |
| GET | `/budgets` | List budgets |
| POST | `/budgets` | Create budget |
| PUT | `/budgets/{id}` | Update budget |
| GET | `/dashboard` | Spending summary |
| GET | `/notifications` | List notifications |
| PATCH | `/notifications/{id}/read` | Mark notification as read |

Example expense request:

```json
{
  "categoryId": 1,
  "amount": 50.00,
  "description": "Lunch",
  "expenseDate": "2026-11-28"
}
```

Use REST for immediate user-facing operations and queries. Use Kafka for asynchronous follow-up processing, not basic CRUD.

## 7. Repository structure

```text
expense-tracker/
├── .github/
│   └── workflows/
│       └── ci.yml
├── backend/
│   ├── .mvn/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/expensetracker/
│   │   │   │   ├── ExpenseTrackerApplication.java
│   │   │   │   ├── config/
│   │   │   │   ├── common/exception/
│   │   │   │   ├── auth/
│   │   │   │   ├── user/
│   │   │   │   ├── expense/
│   │   │   │   │   ├── Expense.java
│   │   │   │   │   ├── ExpenseController.java
│   │   │   │   │   ├── ExpenseService.java
│   │   │   │   │   ├── ExpenseRepository.java
│   │   │   │   │   ├── dto/
│   │   │   │   │   └── event/
│   │   │   │   ├── category/
│   │   │   │   ├── budget/
│   │   │   │   ├── report/
│   │   │   │   └── notification/
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── db/migration/
│   │   └── test/java/com/expensetracker/
│   ├── pom.xml
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── Dockerfile
│   └── .dockerignore
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── app/
│   │   │   ├── core/
│   │   │   ├── shared/
│   │   │   ├── layouts/
│   │   │   ├── features/
│   │   │   │   ├── auth/
│   │   │   │   ├── dashboard/
│   │   │   │   ├── expenses/
│   │   │   │   ├── categories/
│   │   │   │   └── budgets/
│   │   │   ├── app.config.ts
│   │   │   └── app.routes.ts
│   │   └── main.ts
│   ├── angular.json
│   ├── package.json
│   ├── pnpm-lock.yaml
│   ├── Dockerfile
│   └── .dockerignore
├── compose.yaml
├── .env.example
├── .gitignore
└── README.md
```

This is the target structure, not a requirement to create empty modules upfront. Keep generated wrapper and build configuration files.

## 8. Project initialization

### Prerequisites

Install a compatible JDK, Node.js version supported by the chosen Angular release, pnpm, Git and Docker with Compose.

```bash
mkdir expense-tracker
cd expense-tracker
git init
```

### Backend — Spring Initializr

Generate the official backend template at https://start.spring.io/.

| Setting | Value |
|---|---|
| Project | Maven |
| Language | Java |
| Spring Boot | Stable 4.x release |
| Group | com.expensetracker |
| Artifact | expense-tracker |
| Package name | com.expensetracker |
| Packaging | Jar |
| Java | 25 |
| Configuration | YAML |

Select Spring Web, Spring Data JPA, PostgreSQL Driver, Validation, Flyway Migration and optionally Lombok and DevTools. Add Spring Security and Spring for Apache Kafka when implementing those modules. Add a compatible Springdoc OpenAPI dependency manually. Ensure Flyway PostgreSQL support is present.

Extract the generated project into `backend/`.

### Frontend — Angular CLI

```bash
npx @angular/cli@latest new frontend --routing --standalone --strict --ssr=false --skip-git --package-manager=pnpm --style=css
```

Choose a compatible stable CLI version and configure Tailwind CSS using the official Angular instructions for that version: https://angular.dev/guide/tailwind.

### Local development

Once `compose.yaml` defines PostgreSQL and Kafka, start the infrastructure from the repository root:

```bash
docker compose up -d postgres kafka
```

After configuring database connection settings, run the backend:

```bash
cd backend
./mvnw spring-boot:run
```

In another terminal, run the frontend:

```bash
cd frontend
pnpm start
```

Planned local endpoints:

| Service | Address |
|---|---|
| Angular | http://localhost:4200 |
| Spring Boot | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |
| PostgreSQL | localhost:5432 |
| Kafka | localhost:9092 |

Configure Angular development proxy or appropriate CORS settings. Keep secrets in local environment variables and exclude `.env` from Git.

## 9. Docker and CI

Initially run PostgreSQL and Kafka in Docker while developing the backend and frontend locally. Later add application Dockerfiles and configure all four services in Compose. Use service health checks, persistent database volumes, internal service DNS and localhost-bound published ports where appropriate.

Once all services are configured:

```bash
docker compose up --build -d
docker compose down
```

GitHub Actions workflow (`.github/workflows/ci.yml`) should run on pushes and pull requests:

1. Check out the source code.
2. Set up Java and cache Maven dependencies.
3. Run `./mvnw clean verify` in `backend/`.
4. Set up Node.js and pnpm; install locked dependencies and build Angular.
5. Optionally build Docker images without publishing them.

Configure a test profile or CI service containers for any tests requiring a database or broker. CI does not deploy the application.

## 10. Testing strategy

Keep testing simple. JUnit and Mockito are normally provided by `spring-boot-starter-test`.

- JUnit: test positive amount validation, budget calculations and business rules.
- Mockito: mock repositories and verify expense service behavior and ownership checks.
- Swagger UI: manually verify REST endpoints, authentication and error responses.
- GitHub Actions: execute automated tests and builds.
- Testcontainers: optional future enhancement for real database and Kafka integration tests.

## 11. Development roadmap

### Phase 1 — Foundation
- [ ] Initialize monorepo and official backend/frontend templates.
- [ ] Configure PostgreSQL with Docker Compose.
- [ ] Configure database connectivity and Flyway.

### Phase 2 — Core backend
- [ ] Implement category and expense modules.
- [ ] Implement DTOs, validation and centralized exception handling.
- [ ] Configure Swagger UI and test core APIs.
- [ ] Add JUnit and Mockito tests.

### Phase 3 — Business features
- [ ] Implement registration, login and JWT authorization.
- [ ] Enforce user ownership across endpoints before exposing personal data.
- [ ] Implement budgets and dashboard queries.
- [ ] Add Kafka events and notification processing.

### Phase 4 — Frontend
- [ ] Configure Tailwind CSS and application layout.
- [ ] Build authentication and expense management screens.
- [ ] Build dashboard, category and budget screens.
- [ ] Connect REST APIs and display validation errors.

### Phase 5 — DevOps
- [ ] Build backend and frontend Dockerfiles.
- [ ] Complete full-stack Docker Compose configuration.
- [ ] Configure GitHub Actions CI.
- [ ] Verify clean local setup and update documentation.

## 12. Out of scope

Microservices, Kubernetes, Redis, Terraform, cloud deployment, CQRS, complex monorepo tooling and Testcontainers are not required for the initial project. Add them only when justified by a real requirement.

## 13. Assessment preparation

The expense tracker is a practice project. The actual Chubb assessment concerns insurance claims management, prefers Spring Boot or .NET, Angular, REST and Kafka, prioritizes backend quality, and requires meaningful commits, a locally runnable application and an AI working journal. Its target is 2–3 hours with a hard cap of 5 hours. Public hosting is prohibited.

Transfer the architectural lessons rather than submitting the expense tracker. For the actual assessment, document AI prompts, accepted suggestions, challenged decisions and overrides as work progresses. Confirm whether pre-existing boilerplate reuse is permitted before relying on it. Do not use proprietary company data or branding.

## 14. References

- Spring Initializr: https://start.spring.io/
- Spring Boot: https://spring.io/projects/spring-boot
- Angular CLI: https://angular.dev/tools/cli
- PostgreSQL: https://www.postgresql.org/docs/
- Apache Kafka: https://kafka.apache.org/
- Docker Compose: https://docs.docker.com/compose/
- GitHub Actions: https://docs.github.com/actions

---

**Status:** Planning document. The application, configuration files and workflows have not yet been implemented or tested. The architecture and feature scope are proposed decisions for this practice project.
