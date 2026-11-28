# Expense data and API

The running Spring application generates the API contract. The reviewable copy is [OpenAPI JSON](../api/openapi.json); [API examples](../api/examples.md) show every route, authentication requirement, common status code and request shape. `ver/compare_openapi.py` compares that copy with the running backend.

Each protected request is scoped to the authenticated user. The frontend sends ISO dates (`YYYY-MM-DD`) and decimal money values; PostgreSQL stores money as `NUMERIC(19,2)`.

## Relational model

Flyway creates the schema. `V1__initial_schema.sql` defines the original tables; `V2__budget_alert_outbox.sql` adds reliable event publication. Applied migrations are immutable. Add a new `V3__...` migration for future schema changes.

```mermaid
erDiagram
    USERS ||--o{ CATEGORIES : owns
    USERS ||--o{ EXPENSES : records
    CATEGORIES ||--o{ EXPENSES : classifies
    USERS ||--o{ BUDGETS : sets
    CATEGORIES o|--o{ BUDGETS : scopes
    USERS ||--o{ NOTIFICATIONS : receives
    BUDGETS ||--o{ NOTIFICATIONS : triggers
    USERS ||--o{ BUDGET_RECALCULATION_OUTBOX : queues

    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash
    }
    CATEGORIES {
        bigint id PK
        bigint user_id FK
        varchar name
    }
    EXPENSES {
        bigint id PK
        bigint user_id FK
        bigint category_id FK
        numeric amount
        date expense_date
    }
    BUDGETS {
        bigint id PK
        bigint user_id FK
        bigint category_id FK
        date month
        numeric amount
    }
    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        bigint budget_id FK
        smallint threshold
    }
    BUDGET_RECALCULATION_OUTBOX {
        bigint id PK
        bigint user_id FK
        date month
        timestamptz published_at
    }
```

## Rules

- Money uses PostgreSQL `NUMERIC(19,2)` and Java `BigDecimal`; amounts must be positive.
- `expense_date` is the date the user spent money. A budget's `month` is always the first day of that month.
- A category belongs to one user. Composite foreign keys on expenses and scoped budgets prevent a user's record from referencing someone else's category.
- Email is unique ignoring case. Category names are unique per user ignoring case. A user can have one overall budget and one budget per category per month.
- Notifications are unique for each budget and threshold (80 or 100). The outbox can contain repeated recalculation requests; the consumer handles them safely.
- Expense indexes support user/date and user/category/date filtering. The outbox has a partial index over unpublished rows.
- Description search uses a case-insensitive substring match. Its leading wildcard cannot use a normal B-tree index; if the expense table becomes large, measure query plans and consider a PostgreSQL trigram index. Pagination already limits response size.
- Deleting a user cascades to their records. Deleting a category with referenced expenses or budgets is blocked by its foreign keys.

## Migration checks

Before changing the schema, create a [backup](RUNBOOK.md#database-backup-and-restore). Run migrations against both an empty database and a restored copy of existing data. Check `flyway_schema_history`, row counts and representative queries after migration. Never edit an applied migration to make a new database pass.
