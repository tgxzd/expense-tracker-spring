# API examples

The complete endpoint and schema list is in [openapi.json](openapi.json). Swagger UI is available at `http://localhost:18081/swagger-ui/index.html` after starting the stack. The browser app calls the same API through its `/api/v1` proxy.

## Endpoint map

Paths below are relative to `http://localhost:18081`. All `/api/v1` calls require a bearer token except registration and login.

| Method | Path | Example input | Success |
| --- | --- | --- | --- |
| `POST` | `/api/v1/auth/register` | name, email, password | `201` token and user |
| `POST` | `/api/v1/auth/login` | email, password | `200` token and user |
| `GET` | `/api/v1/users/me` | bearer token | `200` current user |
| `GET` | `/api/v1/categories` | bearer token | `200` category list |
| `POST` | `/api/v1/categories` | `{"name":"Groceries"}` | `201` category |
| `GET` | `/api/v1/expenses` | `?page=0&size=20&sort=date_desc` | `200` expense page |
| `POST` | `/api/v1/expenses` | categoryId, amount, description, expenseDate | `201` expense |
| `GET` | `/api/v1/expenses/{id}` | expense ID | `200` expense |
| `PUT` | `/api/v1/expenses/{id}` | full expense fields | `200` updated expense |
| `DELETE` | `/api/v1/expenses/{id}` | expense ID | `204` no body |
| `GET` | `/api/v1/budgets` | bearer token | `200` budget list |
| `POST` | `/api/v1/budgets` | categoryId or null, month, amount | `201` budget |
| `PUT` | `/api/v1/budgets/{id}` | full budget fields | `200` updated budget |
| `GET` | `/api/v1/dashboard` | `?month=2026-11-01` | `200` totals, trend, budgets |
| `GET` | `/api/v1/notifications` | `?page=0&size=20` | `200` notification page |
| `GET` | `/api/v1/notifications/unread-count` | bearer token | `200` count |
| `PATCH` | `/api/v1/notifications/{id}/read` | notification ID | `200` updated notification |
| `GET` | `/health` | no token | `200` `{"status":"UP"}` |

Register a user and copy the returned `token` value:

```bash
curl -i http://localhost:18081/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Aizad","email":"aizad@example.test","password":"use-a-local-test-password"}'
```

Set a shell variable for later examples without putting the token in this file:

```bash
read -rsp 'JWT token: ' TOKEN; printf '\n'
```

List categories, then use one returned ID to add an expense:

```bash
curl -H "Authorization: Bearer $TOKEN" http://localhost:18081/api/v1/categories
CATEGORY_ID=1  # replace with an ID from your categories response
curl -i http://localhost:18081/api/v1/expenses \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d "{\"categoryId\":$CATEGORY_ID,\"amount\":42.50,\"description\":\"Lunch\",\"expenseDate\":\"2026-11-28\"}"
```

Expense and notification lists return a page object with `items`, `page`, `size`, `totalItems`, and `totalPages`. Expense search supports `categoryId`, `q`, `from`, `to`, `page`, `size` (1–100), and `sort` (`date_desc`, `date_asc`, `amount_desc`, `amount_asc`).

```bash
curl -G http://localhost:18081/api/v1/expenses \
  -H "Authorization: Bearer $TOKEN" \
  --data-urlencode 'q=Lunch' --data-urlencode 'page=0' --data-urlencode 'size=20'
```

Set an overall monthly budget, then view the dashboard:

```bash
curl -i http://localhost:18081/api/v1/budgets \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"categoryId":null,"month":"2026-11-01","amount":500.00}'
curl -G http://localhost:18081/api/v1/dashboard \
  -H "Authorization: Bearer $TOKEN" --data-urlencode 'month=2026-11-01'
```

The API uses `201` for creation, `204` for deletion, `400` for invalid input, `401` for missing or invalid authentication, `404` for records outside the current user's scope, and `409` for duplicates. Validation responses include a `fields` object with field-specific messages.
