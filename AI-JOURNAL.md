# AI Working Journal — Expense Tracker

This journal records how I used Codex to build and improve the expense tracker, including specification-driven development, agent orchestration, Superpowers skills, engineering decisions, and local verification. The application uses Spring Boot, Angular, PostgreSQL, Kafka, Bun and Docker Compose. Python is used for lightweight verification and operations scripts.

## 1. Specification-driven development

I documented the project specification before implementation to establish a shared reference for functional requirements, business logic, technology choices and architecture. I used the specification to guide AI planning and implementation, rather than relying on disconnected prompts. The improvement requirements in `redo.md` and the UI guide in `docs/ui.md` also helped communicate changes consistently.

I set the technical direction: Spring Boot for REST APIs, Angular with Bun for the frontend, PostgreSQL for persistence, Kafka for budget alerts and Docker Compose for local development. I reviewed implementation changes and adjusted the documentation when requirements or decisions changed.

## 2. Agent orchestration and AI skills

I used Codex as an AI coding partner and an agent orchestration approach to divide development and verification into separate areas. The orchestrator coordinates the work against the documented specification, consolidates findings and identifies integration issues. I retain responsibility for architectural decisions and reviewing the resulting changes.

| Agent responsibility | Scope |
| --- | --- |
| Backend agent | Review Spring Boot services, REST contracts, authentication, validation and business logic; run backend tests. |
| Frontend agent | Review Angular components, API integration, responsive layouts and Playwright browser journeys. |
| Database agent | Review PostgreSQL constraints, Flyway migrations, data integrity, backups and restoration. |
| Integration/testing agent | Check Docker service readiness, API journeys, Kafka alert delivery and interactions between layers. |

The workflow uses specialized agents to focus on different areas rather than treating a single AI-generated implementation as evidence of correctness. Findings are used to guide fixes and rerun relevant checks.

### Superpowers skills

I used Superpowers to support a structured AI-assisted development workflow. Relevant skill areas include the following (individual skill invocations should be checked against the actual Codex session history):

| Skill | Purpose in the workflow |
| --- | --- |
| Brainstorming | Explore requirements, architecture and trade-offs before implementation. |
| Writing plans | Convert the specification into manageable implementation and verification tasks. |
| Dispatching parallel agents | Delegate independent backend, frontend and database checks. |
| Subagent-driven development | Assign focused tasks and review the resulting changes. |
| Test-driven development | Support test-first implementation where appropriate. |
| Systematic debugging | Investigate failures using logs, API responses and browser evidence. |
| Requesting code review | Identify defects and inconsistencies before accepting changes. |
| Verification before completion | Require actual test or command output before claiming success. |

I also consulted the Visualize skill when interpreting the supplied UI references. The Angular interface itself was implemented in code.

## 3. Tools and their roles

| Tool | How it was used |
| --- | --- |
| Codex | Code, documentation, troubleshooting, agent coordination and local verification. |
| Superpowers | Structured planning, development and verification workflow. |
| Visualize skill | Interpretation of two UI reference images. |
| Git | Local change and whitespace checks; commits and push pending at the time of the recorded checks. |
| Bash, `dev.sh`, `curl`, `wget`, `pg_isready` | Local operations and readiness checks. |
| Docker and Docker Compose | Build and run four services with health checks and a persistent database volume. |
| PostgreSQL 18, `psql`, `pg_dump`, `pg_restore` | Persistence, constraint inspection, backup and restoration checks. |
| Java 25, Spring Boot 4.2, Maven wrapper | REST backend implementation and testing. |
| Spring Security and JWT | Authentication and protection of user data. |
| Spring Data JPA and Hibernate | Entity mapping and queries. |
| Flyway | Versioned database migrations, including the V2 alert outbox. |
| Kafka 4.4 | Budget recalculation events. |
| Angular 22, TypeScript 6, Tailwind CSS 4 | Frontend screens, forms, routing and styles. |
| Bun 1.4 | Frontend dependencies, builds and browser-test scripts. |
| Node.js 26, npm and Nginx | Frontend image build tooling and serving/proxying the compiled app. |
| Python 3 standard library | API journey, OpenAPI and link checks, backup and restore scripts. |
| springdoc OpenAPI and Swagger UI | API contract and interactive documentation. |
| JUnit, MockMvc and Mockito | Backend unit and HTTP-level tests. |
| Playwright and Chromium | Desktop and mobile browser journeys and screenshots. |
| GitHub Actions | Configured backend, frontend and packaged integration checks; remote execution not yet verified. |
| Cloudflare Tunnel | Temporary local preview of the expense tracker; permanent hostname not configured. |

## 4. Development journal — 2026-11-28

### Local setup and first checks

**Goal:** Get the full stack running and understand each service.

- Docker Compose started PostgreSQL, Kafka, the backend and frontend. Flyway created the tables automatically.
- The first `psql` attempt occurred while PostgreSQL was starting. Running `docker compose up -d --wait postgres` completed the health check, and `SELECT 1` succeeded.
- A second Spring process could not bind to port 8080. The packaged backend uses host port `18081`; the frontend uses `14200`.
- The backend root returned 404 or 401 because it is an API, not the application page. The frontend and Swagger URLs are documented in the README.

**Decision:** Use `./dev.sh` for common Compose operations and retain database data in a named Docker volume.

### Improvement plan and data safety

**Prompt summary:** “Do for me all” after listing restructuring, Python checks, database design, Docker, API and documentation requirements in `redo.md`.

**Accepted:** Codex saved a PostgreSQL custom dump under the Git-ignored `backups/` directory before migration and checked both fresh and restored databases. Flyway V1 remained unchanged; V2 added `budget_recalculation_outbox`.

**Decision and reasoning:** Use a transactional outbox so expense or budget changes and the recalculation request are saved in the same transaction. A scheduled publisher sends pending rows to Kafka and retries failures. Since events can be delivered more than once, notification uniqueness prevents duplicate 80% and 100% alerts. Keep Spring Boot as the API and Python as lightweight verification and backup/restore tooling.

**Observed result:** Both fresh and restored databases applied V1 and V2; restored data was retained. A cross-user category reference was rejected by the database. After PostgreSQL restarted, a pending outbox row was published without restarting the test backend.

### API and frontend workflow

Codex grouped Angular pages under `features/`, shared API and authentication code under `core/`, and added a shared layout. The backend gained bounded expense and notification pagination, clearer errors, a public database health endpoint, a six-month dashboard trend and budget progress. The OpenAPI contract was saved under `api/` and compared with the running backend.

**Verification:** Playwright covered registration, categories, expenses, monthly budgets, dashboard totals, notifications, sign-out and sign-in at desktop and mobile widths. The Python API journey checked user isolation, invalid expense input, duplicate budgets and the 80% alert.

**Observed result:** Maven passed 6 tests, Angular production build passed, OpenAPI comparison matched 13 paths and 18 operations, and the Python API journey observed the Kafka alert. These are local results, not evidence of remote CI success.

### Design review and UI changes

**Prompt summaries:** “Make it like Claude style” using two supplied images, then “so update the UI.”

**Decision:** Choose the warm, light application direction rather than the dark promotional design. Document tokens, typography, components and responsive rules in [the UI guide](docs/ui.md). Codex implemented paper-toned surfaces, ink text, terracotta actions, serif headings, calmer cards and compact mobile navigation. Expense rows wrap on narrow screens.

**Challenge and correction:** A browser test intermittently failed while waiting for a saved budget. Codex updated the UI to display the successful API response immediately and adjusted the test to verify the budget POST response before checking the UI.

**Observed result:** `bun run build` passed, the rebuilt Docker frontend passed its health check, and desktop and mobile journeys passed afterward. The mobile test also checks horizontal overflow. Test accounts from the final runs were removed. Updated screenshots are under `docs/images/`.

### Documentation corrections I requested

I requested a structure inspired by another project, then challenged the copied filenames because they were too similar. Codex renamed the guides to project-specific subjects. I later shortened the filenames and moved scripts from `verification/` to `ver/`. Codex updated README commands, CI paths and links. Since scripts use the Python standard library, `requirements.txt` was unnecessary and removed.

**Observed result:** `python3 ver/validate_docs.py` passed, and `python3 ver/compare_openapi.py` still matched the running backend after the folder rename.

## 5. Local checks and results

| Check | Recorded local result |
| --- | --- |
| `(cd backend && ./mvnw --batch-mode verify)` | 6 tests passed |
| `(cd frontend && bun run build)` | Production build passed after UI changes |
| `python3 ver/compare_openapi.py` | 13 paths and 18 operations matched |
| `python3 ver/validate_docs.py` | 33 local links passed in the previous journal update |
| `python3 ver/exercise_expense_api.py --allow-write --check-alerts` | API journey and 80% Kafka alert passed against a separate test database |
| `(cd frontend && bun run test:e2e)` | Desktop and mobile Playwright journeys passed against packaged Docker app |
| `./dev.sh check` | Frontend and backend health endpoints responded |

These results were recorded in the existing development journal; they have not been independently rerun for this documentation revision.

## 6. Limitations and pending work

- API and browser scripts create test users; use disposable data or clean up only test accounts.
- Database backups are excluded from Git.
- Commits and push were pending at the time of the recorded checks. Add actual commit hashes and GitHub Actions results when available.
- The temporary Cloudflare preview was for this expense tracker practice project. Do not publicly host the separate Chubb assessment application.
- Confirm individual Superpowers skill invocations and agent execution details against session logs before treating them as an execution record.

## 7. Reflection

The main benefit of this AI-assisted approach was combining documented requirements, focused agent responsibilities, structured development skills and observable verification. I used AI to accelerate implementation, but relied on actual database checks, API responses, builds and browser tests to evaluate the result. I also challenged naming and implementation choices where necessary instead of automatically accepting generated output.
