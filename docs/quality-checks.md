# Quality checks

Run local commands from the repository root after `./dev.sh up`. Before the Maven command, load database and JWT settings with `set -a; source .env; set +a`. The scripts in `ver/` use only the Python 3 standard library.

| Case | Command or test | Expected result |
| --- | --- | --- |
| Backend API and database rules | `(cd backend && ./mvnw verify)` | Authentication, ownership, validation, pagination, dashboard month and outbox tests pass |
| Angular production build | `(cd frontend && bun install --frozen-lockfile && bun run build)` | Build completes without TypeScript errors |
| Contract drift | `python3 ver/compare_openapi.py` | Committed OpenAPI matches the running API |
| Documentation links | `python3 ver/validate_docs.py` | Local Markdown links resolve |
| API journey | `python3 ver/exercise_expense_api.py --allow-write --check-alerts` | Registration, expense, budget, isolation and 80% alert pass |
| Browser journey | `(cd frontend && bun run test:e2e)` | Desktop and mobile registration, expense, budget, dashboard and sign-in pass |
| Docker health | `./dev.sh check` | Frontend and backend answer HTTP checks |

The contract, API and browser commands need the Docker stack running (`./dev.sh up`). API and browser tests create unique accounts in the configured database; CI runs them on disposable data. For local testing, use a disposable database or delete only the accounts created by your test run.

During the 2026-11-28 local implementation pass, backend verification passed 6 tests, Angular built, the Python smoke test observed the 80% alert, and both packaged-app browser projects passed. A fresh database and a restored backup copy both migrated through Flyway V2. The final browser test accounts were removed after verification. These results do not claim a remote GitHub Actions run.
