# Phase 2 implementation and verification

As of 12 December 2026, the Phase 2 features and documentation are implemented. All recorded database verification below used H2. MySQL is the target deployment database and its native runtime verification is pending. The remaining browser work covers the revised delete confirmation and final visual and accessibility checks.

## Delivered features

| Area | Implemented behavior |
| --- | --- |
| Public pages and accounts | Landing page, registration with duplicate and password-confirmation checks, session login and logout, profile editing and password changes |
| Dashboard and reports | Monthly income, expenses, balance, savings rate, transaction count, category distribution, six-month trends, previous-month comparison, recent entries, budget warnings and custom-date reports |
| Expenses and income | Create, view, edit and delete entries, search descriptions, filter by date, amount and category, sort and paginate, download filtered UTF-8 CSV |
| Budgets and categories | Set or edit a monthly category limit, view actual spending and remaining or exceeded amounts, delete a budget, create and rename private categories, deactivate and reactivate them |
| Recurring entries | Create, edit, activate or deactivate templates, delete unused templates, apply a due occurrence once and advance its scheduled date transactionally |
| Interface | Responsive sidebar, labeled forms, validation and success messages, locally served Bootstrap, accessible chart labels, shared templates and error pages |

The route reference is in the [user guide](USER_GUIDE.md). The [calculation reference](FINANCIAL_CALCULATIONS.md) covers rounding, empty periods, date boundaries and budget thresholds.

## H2 demo data

| Per account | Expenses | Income entries | Custom categories | Monthly budgets | Recurring templates |
| --- | ---: | ---: | ---: | ---: | ---: |
| demo.asha | 40 | 10 | 2 | 6 | 5 |
| demo.dev | 40 | 10 | 2 | 6 | 5 |

The accounts share five default income and nine default expense categories. Each account has 14 expenses and four income entries in December 2026 and 13 expenses and three income entries in each of October and November. Budget examples include 0%, 90% and 126% utilization. Versioned seed markers preserve intentional changes across restarts. [Demo profiles and seed behavior](DEMO_DATA.md)

## Build and live verification

- Both `.\mvnw.cmd clean test` and `.\mvnw.cmd clean package` succeeded. The packaged artifact is `target/fintrack-0.0.1-SNAPSHOT.jar`. All 41 tests passed on isolated in-memory H2, with zero failures, errors or skips. The suites cover 27 workflow cases, nine CSV cases, two filter cases, two demo fixture cases and one application context case.
- The application started on persistent H2 with the default profile. Live HTTP workflows covered registration, login, account and password changes, logout, ledger CRUD, category status changes, budget operations, recurring application and repeated submissions, filters, pagination, sorting and CSV downloads. Health returned UP. [Live workflow script](../scripts/verify-live.ps1)
- The security checks covered CSRF, password hashing, protected pages and rejected cross-account reads and mutations. Owner-scoped report totals were reconciled with the income and expense CSV exports for both demo accounts across all three months.
- Both public demo accounts authenticated successfully. Two separate synthetic verification accounts were retained in the local database, including the test occurrence and its audit history.
- All five Flyway migrations applied and Hibernate validated the H2 schema. Rerunning the demo initializer preserved per-account counts and intentional deletions.
- Chrome was used for demo login, mobile navigation and viewport inspection. The captured views are the [390 px dashboard](screenshots/dashboard-390.png), [1024 px expenses page](screenshots/expenses-1024.png) and [1440 px expenses page](screenshots/expenses-1440.png).

## Data preservation and open verification

During a browser check, an attempt to cancel deletion removed Asha's ₹550 Course materials expense (ID 42). The row was restored from the pre-Phase-2 backup with its original ID, values and timestamps. The database records the restoration in the audit history. A comparison of all eleven application tables confirmed that every original row was preserved. A further restart and read-only live check produced identical before-and-after fingerprints for all eleven tables.

The dialog now submits a deletion only when the user activates **Delete record**. Browser control was stopped before a final interaction test of the revised dialog. HTTP verification confirmed that the application serves the corrected script. The remaining browser checks are Cancel, Escape and explicit confirmation on disposable records, plus a final keyboard, focus and responsive-layout review of the forms.

## Implementation files

- The MVC work is under `src/main/java/com/fintrack/controller` in AuthController, DashboardController, LedgerController, PlanningController, AccountController and ViewDefaults. Related DTOs, owner-scoped repositories, financial and account services, security configuration, exception handling and INR formatting are under the same Java package root.
- The demo expansion is in `config/DemoDataInitializer.java`, `config/DemoHistory.java` and `config/DemoPhaseTwo.java` under that package root. Flyway migrations and Hibernate schema validation remain in place.
- The Thymeleaf pages in `src/main/resources/templates` are index, login, register, dashboard, ledger, transaction-details, transaction-edit, categories, budgets, recurring, recurring-edit, reports, account and error. Shared components are in fragments.html. Styles, scripts and local Bootstrap assets are under `src/main/resources/static`.
- The five test classes are under `src/test/java/com/fintrack`. The live workflow script and the captured screenshots are linked above.
- The documentation includes the README, architecture, working rules, phase plan, setup guide, database design, user guide, calculation reference and demo dataset reference. The ignore rules cover local data, build artifacts and secrets.

To run locally, use `.\mvnw.cmd spring-boot:run` from the workspace and open [FinTrack](http://127.0.0.1:8080). Native MySQL verification, external email, password recovery and production hardening are deferred. The H2 application is ready for final browser acceptance. Phase 3 has not started.
