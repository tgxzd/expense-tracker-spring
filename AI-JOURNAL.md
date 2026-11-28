# AI Working Journal — Expense Tracker

This journal describes the AI-assisted development approach for the Expense Tracker practice project. It is not a record of the separate insurance claims assessment. Prompt examples below are reconstructed summaries, not verbatim transcripts. Confirm the skills used, decisions made and test outcomes against the actual development logs before submission.

## Entry 01 — Specification and requirements documentation

**Prompt / objective (summary):** Document the project specification to establish a clear reference for AI-assisted development.

**Approach:** I documented the project specification, including functional requirements, business logic, technology choices and the intended architecture. The specification serves as a reference for planning implementation and coordinating the backend, frontend, database and testing agents.

**Decision and reasoning:** Use a specification-driven approach rather than relying solely on individual prompts. A shared specification helps keep agents aligned with the project scope, reduces inconsistent assumptions, and provides a basis for reviewing implementation and test coverage.

**Human review:** Review AI-generated changes against the documented requirements and update the specification when an implementation decision changes. Record actual deviations and their reasoning as development progresses.

## Entry 02 — Project planning and technology selection

**Prompt / objective:** Design a full-stack expense tracker using Spring Boot and Angular, with local containerized infrastructure.

**Accepted:** A monorepo with a Spring Boot backend, Angular frontend, PostgreSQL, Flyway, Kafka and Docker Compose. Use REST for user-facing operations and asynchronous messaging for budget alerts.

**Decision and reasoning:** Keep the application in a modular monolith rather than introducing multiple independently deployed backend services. This reduces operational complexity while allowing business features to be separated. Use Bun for frontend dependency installation and builds, and Maven for the Java backend.

**Result:** The project README documents the selected stack and local startup commands. Confirm the implemented architecture against the source code.

## Entry 03 — Agent orchestration

**Prompt / objective (summary):** Use an orchestrator to coordinate specialized AI agents across backend, frontend, database and testing tasks.

**Approach reported:** Agent orchestration was used to divide work into focused responsibilities. The following describes the intended responsibilities; exact agent names and execution details should be checked against session logs.

| Agent responsibility | Scope |
| --- | --- |
| Orchestrator | Break down tasks, coordinate dependencies and consolidate findings |
| Backend | REST endpoints, business logic, validation, security and Kafka integration |
| Frontend | Angular components, forms, API integration and user-facing behavior |
| Database | PostgreSQL schema, Flyway migrations, relationships and data integrity |
| Testing | Check individual layers and end-to-end integration; report failures for correction |

**Reasoning:** Separating responsibilities helps keep context focused and enables independent review. Cross-layer changes still need coordination, especially API contracts, schema changes and authentication.

**Verification:** Confirm actual agent outputs and any changes accepted or rejected from the development logs. Agent completion alone is not evidence that a test passed.

## Entry 04 — AI skills and development workflow

**Prompt / objective (summary):** Apply structured AI development skills, including Superpowers, to plan implementation and review changes rather than generating the entire application in one step.

**Skills to record if actually used:**

| Skill / practice | Purpose |
| --- | --- |
| Superpowers — brainstorming | Clarify requirements and compare implementation approaches |
| Superpowers — writing plans | Break features into actionable tasks |
| Superpowers — subagent-driven development | Delegate implementation and review to focused agents |
| Superpowers — dispatching parallel agents | Coordinate independent tasks where dependencies permit |
| Superpowers — test-driven development | Define expected behavior and use tests to guide implementation |
| Superpowers — systematic debugging | Investigate root causes before applying fixes |
| Superpowers — requesting code review | Review correctness, security and maintainability |
| Superpowers — verification before completion | Require fresh evidence before claiming work is complete |

**Reasoning:** A structured workflow helps reduce uncontrolled code generation, encourages small changes and makes AI recommendations easier to review.

**Verification:** Retain only the skills actually invoked. Add concrete examples of their outputs and decisions from the session history.

## Entry 05 — Backend and database

**Prompt / objective (summary):** Implement account authentication, expense tracking by category, monthly budgets and dashboard summaries using Spring Boot and PostgreSQL.

**Accepted:** Spring Security and JWT for protected user data, Spring Data JPA for persistence, and Flyway for versioned database migrations.

**Review considerations:** Verify user ownership of expenses and budgets, request validation, monetary precision, and consistency of entity mappings with migrations. These are review criteria, not claims that specific defects were found or fixed.

**Reasoning:** Versioned migrations make database setup reproducible. Authorization must be enforced on the backend rather than relying on frontend route protection alone.

## Entry 06 — Frontend and API integration

**Prompt / objective (summary):** Develop an Angular interface for registration, expense management, monthly budgets, dashboard and budget alerts.

**Accepted:** Angular, TypeScript and Tailwind CSS, with Bun for frontend tooling.

**Review considerations:** Check API request and response contracts, authentication handling, loading states, form validation and error messages. Verify that the frontend uses the intended backend URL.

**Reasoning:** Keeping API integration and presentation concerns separate makes the frontend easier to maintain and test.

## Entry 07 — Kafka and budget alerts

**Prompt / objective (summary):** Use Kafka to process budget alerts asynchronously when spending changes.

**Accepted:** REST for expense and budget operations; Kafka for asynchronous budget-alert processing.

**Reasoning:** Users should not need to wait for notification processing to complete before receiving a response to an expense operation. Kafka also provides practice with event-driven communication.

**Review considerations:** Check event publishing relative to database transactions, duplicate event handling and behavior when Kafka is unavailable. Document the actual delivery guarantees and limitations of the implementation rather than assuming exactly-once delivery.

## Entry 08 — Docker and local development

**Prompt / objective (summary):** Make the project runnable locally without manually installing and configuring each application service.

**Accepted:** Docker Compose for the frontend, backend, PostgreSQL and Kafka; an environment template and `dev.sh` helper script for local development.

**Reasoning:** A consistent local environment reduces setup friction and makes the project easier to demonstrate. Flyway manages the database schema automatically.

**Documented startup commands:**

```bash
cp .env.example .env
./dev.sh rebuild
./dev.sh status
./dev.sh check
```

The README documents the frontend at `http://localhost:14200` and Swagger UI at `http://localhost:18081/swagger-ui/index.html`.

## Entry 09 — Multi-agent testing and verification

**Prompt / objective (summary):** Coordinate testing across the database, backend and frontend, then consolidate findings and investigate any integration failures.

| Area | Verification scope | Actual result / evidence |
| --- | --- | --- |
| Database | PostgreSQL connectivity, Flyway migrations, constraints and persistence | Pending confirmation |
| Backend | Authentication, expense CRUD, budget calculations, authorization and API responses | Pending confirmation |
| Frontend | Build, registration/login, expense forms, dashboard and error handling | Pending confirmation |
| Kafka | Event publishing, consumption and budget alert behavior | Pending confirmation |
| Integration | Frontend → API → database → budget alert workflow | Pending confirmation |
| Docker | Container startup, service status and HTTP responses | Pending confirmation |

**Decision and reasoning:** Review each layer independently and verify cross-layer behavior before treating the project as complete. Use actual command output and observed behavior to validate AI-generated changes.

## Entry 10 — Human review and AI overrides

Record actual examples of recommendations challenged or overridden. The following fields are intentionally left for confirmation rather than inventing development history.

- **AI recommendation:** [Actual recommendation]
- **Accepted / challenged / overridden:** [Actual decision]
- **Reasoning:** [Why the decision was made]
- **Verification:** [Test output, observed behavior or commit reference]

## Final reflection

AI was used as a development assistant and agent orchestration was used to coordinate work across application layers, as reported by the developer. The project documentation identifies the final technology choices and local setup. The developer remains responsible for reviewing generated code, checking integration contracts, and validating application behavior. Add actual test results, specific rejected suggestions, and relevant commit references before treating this journal as a completed record of the development process.
