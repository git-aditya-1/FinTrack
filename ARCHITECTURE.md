# FinTrack architecture

FinTrack is a Java 17-compatible Spring Boot MVC application. A single process serves the Thymeleaf interface and runs the financial services. MySQL is the target relational database. The same services and repositories run against embedded H2 for the standalone demo and tests. The recorded runtime verification used H2. [Verification results](docs/PROGRESS.md)

## From browser to database

| Layer | Responsibility |
| --- | --- |
| Spring Security filters | Authenticate the session, require sign-in for private pages and validate CSRF tokens before MVC handles form submissions. |
| MVC controllers and DTOs | Bind and validate user input, look up the authenticated client, and return a view, a redirect or a CSV response. |
| Java services | Enforce ownership and category rules, calculate financial results, record audit events and define database transaction boundaries. Dependencies are passed through constructors. |
| Spring Data JPA and Hibernate | Execute parameterized queries, combine records into grouped totals and persist changes through JDBC. Owner-scoped lookups include the client ID. |
| Thymeleaf and static assets | Render model values as HTML. Shared fragments provide navigation, form errors, budget rows, pagination and confirmation dialogs. Bootstrap CSS and the application styles and scripts are served locally. |

The `Client` profile owns financial records. For example, when a signed-in user submits an expense, the controller resolves the client from the session principal. The service checks that the selected category is active, available to the client and of type expense. It saves the expense and its audit event in a single transaction. A successful submission redirects to the expense ledger. [Controller routes](docs/USER_GUIDE.md#route-reference)

## Persistence and calculations

Flyway runs five ordered migrations to define eleven application tables and seed the shared role and categories. Hibernate validates the schema at startup. Open Session in View is disabled. The `mysql` profile uses Connector/J and environment-supplied connection settings. The `demo` profile uses file-backed H2, and automated tests activate an in-memory H2 profile. Native MySQL verification is pending. [Database design](docs/DATABASE_DESIGN.md) · [Profile setup](docs/SETUP.md)

The dashboard queries income, expenses, transaction counts and category totals for one client and reporting period. Java services compute balances, percentages and budget states with `BigDecimal`. CSV exports fetch filtered pages of 100 rows and escape user-entered fields. Applying a recurring template uses a row lock and a unique template/date constraint to record an occurrence and advance the date in one transaction. [Financial calculations](docs/FINANCIAL_CALCULATIONS.md)
