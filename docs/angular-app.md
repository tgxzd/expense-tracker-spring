# Angular app

Angular serves six screens: sign-in/registration, dashboard, expenses, categories, budgets and notifications. `app.routes.ts` protects the app screens with `authGuard`; the login route remains public. The frontend uses Bun for dependencies and builds.

| Folder | Responsibility |
| --- | --- |
| `src/app/core` | API client, JWT session state, shared models, error messages, unread count state |
| `src/app/features` | Screen components grouped by business area |
| `src/app/shared` | Navigation and page shell |
| `e2e` | Desktop and mobile browser journey |

The API client calls relative `/api/v1` URLs. An HTTP interceptor attaches the JWT from session storage; Nginx proxies requests to Spring. Sign-out clears the stored session. The layout refreshes the unread notification count every 15 seconds.

Expense browsing supports search, category/date filters, sorting and bounded pages. Forms show validation and request errors, while loading and empty states explain what is happening. The dashboard shows totals, a six-month trend, category shares, recent expenses and budget progress. Navigation shifts from a sidebar on wider screens to a compact top section on narrow screens.

See [UI design](ui.md) for visual rules and [test cases](quality-checks.md) for the browser checks.
