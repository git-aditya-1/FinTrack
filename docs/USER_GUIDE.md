# Using FinTrack

Create an account with a username of 3–50 letters, numbers, dots, underscores or hyphens. Enter the same password in both password fields. Passwords require 8–72 characters and at most 72 UTF-8 bytes. When running the standalone demo, you can also sign in with one of the two public accounts. [Demo logins](DEMO_DATA.md)

## Financial workspace

Select a month on Dashboard to view income, expenses, balance, savings rate, transaction counts, spending distribution and six-month trends. Budget warnings use category spending for the selected month. Recent transactions show up to five records.

Expenses and Income list ten records per page. Use the description search, category, date and amount filters, then choose a sort field and direction. Pagination and CSV export retain these filters. Dates include both the starting and ending days. Clear filters returns to the full list.

Choose Add transaction to enter an amount, compatible category, date/time and description. View opens record details. Edit saves changes. Delete opens a confirmation dialog. Cancel or Escape closes it. Delete record submits the deletion with CSRF protection.

## Planning

Budgets accepts expense categories. Saving a limit for an existing client/category/month updates that budget instead of adding a duplicate. Utilization, remaining funds and over-budget amounts use persisted category transactions. You can delete an owned budget.

Categories lists shared defaults, custom categories and inactive entries. You can create, rename, deactivate and reactivate your own categories. Deactivation preserves their historical transactions and excludes the category from new-entry choices.

Recurring transactions are templates for ledger records. Create or edit an income or expense template, choose a frequency and next due date, then manually apply a due occurrence. This records an entry and advances its date atomically. A repeated submission for the same due date is rejected. Applied templates retain their occurrence history and can be deactivated. Unapplied templates can be deleted. Existing quarterly templates remain editable for compatibility.

Reports supports a reporting month and an optional custom date range. Summary totals and category analysis use that range. Budget comparisons use the full selected month. Download expense and income CSV files independently.

## Account

Account displays your username, profile, email and creation date. Save profile edits or change your password by supplying the current password and a matching new password confirmation. Password inputs are cleared when the page is rendered. Sign out ends the session.

Mobile navigation opens with Menu. Escape closes it. Tables scroll horizontally when their columns exceed the viewport. Keyboard focus, chart labels and textual budget states accompany color cues.

## Route reference

For ledger routes, replace `{type}` with `EXPENSE` or `INCOME`. A record's `{id}` comes from its owner-scoped list. Signed-in forms include a CSRF token.

| Controller or handler | GET | POST |
| --- | --- | --- |
| AuthController and Spring Security | `/`, `/register`, `/login` | `/register`, `/login`, `/logout` |
| DashboardController | `/dashboard` | — |
| LedgerController | `/transactions/{type}`, `/transactions/{type}/new`, `/transactions/{type}/{id}`, `/transactions/{type}/{id}/edit`, `/transactions/{type}/export` | `/transactions/{type}`, `/transactions/{type}/{id}`, `/transactions/{type}/{id}/delete` |
| PlanningController, categories | `/categories` | `/categories`, `/categories/{id}/rename`, `/categories/{id}/archive`, `/categories/{id}/activate` |
| PlanningController, budgets | `/budgets` | `/budgets` (create or update), `/budgets/{id}/delete` |
| PlanningController, recurring entries | `/recurring`, `/recurring/{id}/edit` | `/recurring`, `/recurring/{id}`, `/recurring/{id}/apply`, `/recurring/{id}/archive`, `/recurring/{id}/activate`, `/recurring/{id}/delete` |
| PlanningController, reports | `/reports` (uses the two ledger export routes for downloads) | — |
| AccountController | `/account` | `/account`, `/account/password` |
| Actuator | `/actuator/health` | — |
