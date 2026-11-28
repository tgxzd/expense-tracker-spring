# UI design — warm editorial direction

This is the design specification for the Expense Tracker interface. The Angular screens now use this warm editorial direction while keeping the product focused on expenses, budgets and alerts. The screenshots below show the implemented sign-in and dashboard screens.

| Sign in | Dashboard desktop | Dashboard mobile |
| --- | --- | --- |
| [View sign-in](images/sign-in.png) | [View dashboard](images/dashboard.png) | [View mobile dashboard](images/dashboard-mobile.png) |

## References and interpretation

| Reference | Details to carry into Expense Tracker | Where they belong |
| --- | --- | --- |
| [claude1.webp](images/claude1.webp) | Deliberate type hierarchy, generous empty space, a strong focal point and restrained chrome | Page titles and the dashboard overview; the dark cinematic treatment is suitable only for an optional marketing page |
| [claude2.webp](images/claude2.webp) | Warm paper background, calm centered composition, serif headline, thin dividers, soft white surfaces and muted terracotta action | The authenticated app, forms and navigation |

The first reference is a dark promotional page; the second is a light application form. The expense tracker should use the light direction for daily work. Do not copy either product's logo, exact wording, illustrations or upload controls. There is no file upload feature in this app.

## Product feel

Quiet, personal and clear. The interface should feel like a well-kept financial notebook: warm paper behind the content, ink-colored text, a small terracotta accent and enough room for numbers to breathe. Financial data remains the focal point. Decoration must never obscure amounts, dates or status.

## Design tokens

Use CSS variables in `frontend/src/styles.css` so page components share one palette. These values are the starting specification; adjust only after checking the rendered desktop and mobile screens.

| Role | Token | Value | Use |
| --- | --- | --- | --- |
| Canvas | `--canvas` | `#F7F5F0` | App background |
| Surface | `--surface` | `#FFFEFC` | Cards, forms and navigation |
| Soft surface | `--surface-muted` | `#F0ECE5` | Selected navigation, chart tracks and empty states |
| Ink | `--ink` | `#2F2A25` | Headings, amounts and main text |
| Muted ink | `--ink-muted` | `#6B645B` | Help text, labels and dates |
| Line | `--line` | `#E4DED5` | Dividers and input borders |
| Accent | `--accent` | `#A64F34` | Primary button, active navigation and links |
| Accent hover | `--accent-hover` | `#8F442E` | Hover and pressed controls |
| Accent wash | `--accent-wash` | `#F5E8E1` | Selected controls and subtle highlights |
| Warning | `--warning` | `#98552E` | 80% budget state, with text label |
| Danger | `--danger` | `#9D3934` | 100% budget state, errors and delete action |
| Success | `--success` | `#476C55` | Saved confirmation, with text label |

White text on the accent button and main ink on the canvas meet normal-text contrast targets with these values. Status information must also have a label or percentage; color alone is insufficient. The warm palette replaces the previous emerald and slate emphasis.

## Typography

- Use a serif family such as Georgia for page titles, the main dashboard amount and short feature headings. Keep body text, forms, navigation and table data in the system sans-serif stack.
- Desktop page title: 38–44 px, regular serif, about 1.15 line height. Mobile title: 32–36 px. Section headings: 22–26 px serif. Body: 15–16 px sans. Labels and navigation: 14–15 px sans.
- Use tabular numerals for amounts, percentages and dates. Keep currency and value together on one line when space allows; show MYR and two decimals consistently.
- Use sentence case. Reserve uppercase for tiny section markers, not every heading. Prefer plain labels such as “Add expense” and “Monthly budget”.

## Layout and spacing

- Desktop: a quiet left navigation rail around 232–256 px wide and a content area capped around 1120 px. Put content on the warm canvas; the rail uses the light surface and one dividing line.
- Keep page content within 24–32 px side padding on desktop and 16–20 px on mobile. Use an 8 px spacing rhythm with 24–32 px between major sections.
- Cards use the light surface, a 1 px border, a 12–16 px radius and little or no shadow. Use a divider instead of stacking many heavy cards.
- Forms should have a readable maximum width. Align labels above controls. Leave enough room around the primary action to make its result clear.
- At narrow widths, move navigation above content or behind an accessible menu. Never require horizontal scrolling to read an expense, budget or notification. Let filters wrap into rows.

## Shared components

| Component | Required treatment |
| --- | --- |
| Navigation | Wordmark in ink, muted subtitle, active item with accent text and a soft accent wash; unread count as a labeled badge |
| Primary button | Solid accent, white text, 44 px minimum touch height, visible hover/focus/disabled states |
| Secondary button | Surface fill, thin line, ink text; used for cancel, reset and pagination |
| Input/select | Surface fill, thin warm line, clear label, visible focus ring and inline validation message |
| Card | Soft surface, light border, modest radius; title and amount align on a clear grid |
| Alert | Icon or text label plus color; warning and danger states remain readable without color |
| Empty state | Brief explanation and one useful next action when available |
| Loading state | Reserved space or a short status message so content does not jump unexpectedly |

Avoid gradient hero cards, bright green charts, heavy drop shadows and decorative imagery inside the authenticated app. The references achieve their effect through composition and type, not through constant ornament.

## Screen specifications

### Sign in and registration

Center a narrow form on the paper canvas. Put the product name above a serif welcome heading and one short supporting sentence. The form surface is light with a thin border. Keep the account-switch action below the primary button. Show errors next to the form without shifting the whole layout dramatically.

### Dashboard

Lead with the selected month and total spent in a quiet overview block. Make the amount the largest visual element; use ink text, not a saturated full-width fill. Place the month picker near the heading. Below it, show the six-month trend and budget progress, then category breakdown and recent expenses. Charts use a muted track and accent marks; every bar has a month and amount label. Budget rows show spent, limit and percentage in text.

### Expenses

Keep the expense list and add/edit form visible together on wide screens. On mobile, put the add action before the list and reveal a compact form without losing the current filters. Search, category, date and sort controls should be grouped and clearly labeled. Amounts align right; description, category and date remain easy to scan. Keep edit and delete actions distinct.

### Budgets and categories

Use the same page header and form treatment. Budget cards prioritize the limit, spent amount, remaining amount and utilization. Use a warm progress track with textual threshold status. Category names should be readable without decorative icons that could imply a category type the user did not choose.

### Notifications

Show unread items with a subtle accent mark and stronger title weight, plus a “Mark read” action. Give each alert its date and budget threshold. Keep pagination and empty states visible. Use text such as “80% of budget used” alongside any warning color.

## Responsive and accessibility checks

- Verify at 1280×800 desktop and 390×844 mobile, then inspect an intermediate tablet width. Check the sign-in, dashboard, expenses, budgets and notifications screens.
- Every interactive control needs a visible name, keyboard access and a focus indicator. Focus rings should have at least 2 px width and clear separation from the control.
- Maintain at least 4.5:1 contrast for normal text and 3:1 for large text or meaningful UI boundaries. Do not use muted ink on the soft surface for small essential labels without checking contrast.
- Support browser zoom to 200% without clipped actions or overlapping cards. Respect reduced-motion settings; any transitions should be short and nonessential.
- Announce save, delete, loading and validation results with the existing status and alert regions. Preserve the current form and API behavior during the visual redesign.

## Implementation and checks

- Shared tokens and component styles are in `frontend/src/styles.css`. The layout and sign-in screen use the new shell and typography.
- Dashboard, expenses, budgets, categories and notifications use the warm palette. The expense list wraps on mobile instead of requiring horizontal scrolling. Budget results appear as soon as the save succeeds.
- `bun run build` passed. The packaged Docker frontend passed the registration, expense, budget, dashboard, sign-out and sign-in browser journey at 1280×800 and 390×844. Test accounts were removed after the run.
- Screenshots above document sign-in and the dashboard at both widths. A manual pass at tablet width, 200% zoom and keyboard-only navigation is still useful before a public release.
