# Spending insights

`GET /api/v1/dashboard?month=YYYY-MM-01` returns a per-user report for the selected calendar month. The backend calculates reports directly from PostgreSQL, so totals are available immediately after an expense write. Kafka is used for notifications.

| Result | Calculation | Frontend display |
| --- | --- | --- |
| Monthly total | Sum of the user's expenses whose dates fall in the selected month | Main amount card |
| Category breakdown | Monthly expense sum grouped by category | Category amount and share bars |
| Six-month trend | Monthly totals for the selected month and five preceding months | Bar chart |
| Recent expenses | Most recent expenses within the selected month | Recent list |
| Budget progress | Eligible monthly spending divided by each budget limit | Amounts, percentage and progress bar |

An overall budget includes all of the user's expenses in its month. A category budget includes only expenses in that category and month. Budget utilization reaches 80% or 100% when alerts become eligible. The consumer records each threshold once per budget, so a later event does not create duplicate alerts.

Use the dashboard month selector to compare months. Currency is displayed in MYR with two decimal places. The [browser journey](quality-checks.md) checks that an expense and budget appear in the selected month's report.
