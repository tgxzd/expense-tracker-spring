# Spring API

Spring Boot exposes the REST API under `/api/v1`. The source is grouped by business area: `auth`, `category`, `expense`, `budget`, `notification`, `report` and `user`; `common` contains shared errors, pagination, OpenAPI and health behavior. [OpenAPI](../api/openapi.json) is the route and schema reference.

## Request path

1. Registration creates a user and starter categories. Login returns a JWT. Spring Security reads its subject on protected requests.
2. Controllers validate input and use the current user ID when they query or change records. Looking up another user's expense returns 404.
3. Expense and budget writes add a budget recalculation row to PostgreSQL in the same transaction.
4. A scheduled publisher sends pending rows to Kafka. The consumer recalculates spending and inserts 80% or 100% budget notifications. Database uniqueness prevents duplicate alerts.

`ExpenseService` handles expense writes and ownership. `DashboardController` computes the selected month's total, category amounts, recent expenses, six-month trend and budget progress. `PageView` gives expense and notification lists a consistent `items`, `page`, `size`, `totalItems`, `totalPages` shape.

## Errors and health

The API uses 400 for invalid fields, 401 for missing or invalid credentials, 404 for a record outside the user's scope, and 409 for duplicates. Error JSON contains a timestamp, status, message and optional field errors. `GET /health` is public and checks database connectivity for Docker and CI.

Flyway applies immutable schema changes at startup. [Data rules](expense-data-and-api.md) describe the foreign keys and indexes. [Test cases](quality-checks.md) list the checks that exercise these behaviors.
