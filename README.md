# FinTrack — Personal Finance Management System

![Java 17](https://img.shields.io/badge/Java-17-34495e) ![Spring Boot 4.0.10](https://img.shields.io/badge/Spring_Boot-4.0.10-356d31) [![MIT License](https://img.shields.io/badge/License-MIT-176856)](LICENSE)

FinTrack is a full-stack Java application that shows where your money went, how much you saved and which budgets need attention. Every figure comes from your income and expense records. The same ledger powers the dashboard, category budgets, reports and CSV downloads.

[Features](#features) · [Standalone demo](#standalone-demo) · [MySQL setup](#mysql-setup) · [Screenshots](#screenshots) · [Architecture](#system-architecture) · [Verification](#testing-and-verification) · [License](#license)

## Overview

A Spring MVC application renders the workspace with Thymeleaf and Bootstrap. Java services calculate balances and apply recurring entries, while relational constraints keep budgets and recurring occurrences unique. MySQL is the intended primary database. The working standalone demo uses persistent H2, and the automated suite uses isolated in-memory H2. Native MySQL runtime verification is pending.

## Features

| Workspace | What you can do |
| --- | --- |
| Dashboard | Select a month to see income, expenses, net balance, savings rate and transaction count. Review category spending, six-month trends, budget warnings and recent activity. |
| Expenses and income | Add, view, edit and delete records. Search descriptions, filter by category, dates or amount, sort by date or amount, and page through the results. |
| Budgets and categories | Set a monthly limit for an expense category and see the amount available or overspent. Create, rename, deactivate and reactivate private categories alongside shared defaults. |
| Recurring transactions | Maintain weekly, monthly and yearly templates. Manually apply a due occurrence to create a ledger entry and advance the due date in one transaction. |
| Reports and exports | Compare reporting periods, inspect category totals and download matching expenses or income as UTF-8 CSV. Custom-date reports show budget comparisons for the selected calendar month. |
| Accounts | Register, sign in, update a profile and change a password. Each private view uses the signed-in account's client identity. |

The responsive navigation and tables share server-rendered Thymeleaf fragments. Bootstrap, the application stylesheet and the small JavaScript file are served locally. [User guide and routes](docs/USER_GUIDE.md)

## Standalone demo

Install a JDK compatible with Java 17 and put its `bin` directory on `PATH`. In PowerShell, clone the repository and run the Maven Wrapper from the project root. The first build downloads its dependencies.

```powershell
git clone https://github.com/git-aditya-1/FinTrack.git
cd FinTrack
.\mvnw.cmd spring-boot:run
```

With the default profile, the application creates a file-backed SQL database at `data/fintrack.mv.db`. Edits survive a restart. Open the [local login page](http://127.0.0.1:8080/login).

| Demo username | Public demo password |
| --- | --- |
| `demo.asha` | `demo.asha-local` |
| `demo.dev` | `demo.dev-local` |

These public logins and their synthetic records are seeded only in the demo profile for local use. Each account has three reporting months, 40 expenses, 10 income entries, six budgets, five recurring templates and two custom categories. Select Asha's seeded month and compare **Studio supplies** at 126% of budget with **Weekend outings** at 90%. [Demo dataset](docs/DEMO_DATA.md)

## MySQL setup

Use the same checkout and JDK for a native MySQL deployment. The `mysql` profile supplies Connector/J and Flyway's MySQL support. The latest runtime verification used H2.

1. Install and start MySQL Community Server 8.4 locally with its command-line client. Connect with a provisioning account, for example `mysql -u root -p`. [MySQL installation guide](https://dev.mysql.com/doc/refman/8.4/en/installing.html)
2. In that session, create the schema and a dedicated local account. Store the generated password privately when MySQL returns it. The grant covers application operations and the supplied migrations within this schema. [MySQL account creation](https://dev.mysql.com/doc/refman/8.4/en/create-user.html)

   ```sql
   CREATE DATABASE fintrack CHARACTER SET utf8mb4;
   CREATE USER 'fintrack_app'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
   GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
     ON fintrack.* TO 'fintrack_app'@'localhost';
   ```

3. Back in PowerShell, supply the JDBC URL and account for this session. Enter the generated password at the credential prompt.

   ```powershell
   $dbAccount = Get-Credential -UserName 'fintrack_app' -Message 'FinTrack MySQL credentials'
   $env:DB_URL = 'jdbc:mysql://localhost:3306/fintrack'
   $env:DB_USERNAME = $dbAccount.UserName
   $env:DB_PASSWORD = $dbAccount.GetNetworkCredential().Password
   .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=mysql'
   ```

4. On startup, Flyway applies pending versioned migrations to the selected schema. Hibernate then validates its mappings. Create your own account on the [local registration page](http://127.0.0.1:8080/register) and [sign in](http://127.0.0.1:8080/login). Close the dedicated PowerShell session after stopping the application to clear its process environment.

## Screenshots

The captured December dashboard shows ₹62,250.00 of income and ₹23,412.00 of expenses. Its ₹38,838.00 balance is the amount available after those expenses. The expense ledger shows the individual entries behind the total.

![FinTrack mobile dashboard showing the December balance and savings rate at a 390-pixel viewport](docs/screenshots/dashboard-390.png)

![FinTrack desktop expense ledger showing filters, categories, amounts and record actions at a 1440-pixel viewport](docs/screenshots/expenses-1440.png)

[View the expense ledger at a 1024-pixel viewport](docs/screenshots/expenses-1024.png)

## System architecture

```mermaid
flowchart LR
    B[Browser] -->|HTTP request| F[Spring Security filter chain]
    F --> M["Spring MVC controllers<br/>DTO binding and validation"]
    M --> S["Java services<br/>Transaction boundaries"]
    S --> R[Spring Data JPA repositories]
    R --> J[Hibernate and JDBC]
    J -->|mysql profile| DB[(MySQL)]
    J -->|demo or test profile| H[(H2)]
    W[Flyway migrations] --> DB
    W --> H
    M -->|View model| V[Thymeleaf templates]
    V -->|HTML with local Bootstrap CSS and JavaScript| B
```

Spring Security handles authentication and CSRF before a financial form reaches MVC. Controllers bind input and render a view or redirect. Services receive their dependencies through constructors, enforce financial rules and define transaction boundaries. Repositories bind query parameters and return entities, pages or aggregate projections. Flyway owns the schema and Hibernate runs with schema validation and Open Session in View disabled. [Architecture notes](ARCHITECTURE.md)

### How an expense reaches the ledger

```mermaid
sequenceDiagram
    actor B as Browser
    participant F as Security filter chain
    participant C as LedgerController
    participant S as ExpenseService
    participant R as JPA repositories
    participant D as Database
    B->>F: POST /transactions/EXPENSE with form and CSRF token
    F->>C: Authenticated principal and checked request
    C->>C: Bind and validate TransactionRequest
    alt Form contains validation errors
        C-->>B: Render form with field errors
    else Valid form
        C->>C: Resolve client through ClientService using principal username
        C->>S: create(client, request)
        Note over S,D: Spring opens a transaction
        S->>R: Check accessible active category through CategoryService
        R->>D: Read shared or client-owned category
        S->>S: Require expense category
        S->>R: Save expense and record audit event through AuditService
        R->>D: Persist expense and audit rows
        Note over S,D: Commit both writes
        S-->>C: Saved expense
        C-->>B: Redirect to /transactions/EXPENSE
        B->>F: GET /transactions/EXPENSE
        F->>C: Authenticated request
        C->>S: Read client-scoped page
        S->>R: Fetch filtered ledger
        R->>D: Query client expenses
        C-->>B: Render updated ledger with success message
    end
```

## Database architecture

Five Flyway migrations define eleven application tables and seed the shared role and categories. In the diagram, solid lines show declared foreign keys. The dotted line is a logical association recorded by the application.

```mermaid
erDiagram
    clients ||--o| users : "has login"
    users ||--o{ users_roles : "has memberships"
    roles ||--o{ users_roles : "assigned through"
    clients |o--o{ categories : "owns private categories"
    clients ||--o{ expenses : records
    clients ||--o{ incomes : records
    clients ||--o{ budgets : sets
    clients ||--o{ recurring_transactions : schedules
    categories ||--o{ expenses : classifies
    categories ||--o{ incomes : classifies
    categories ||--o{ budgets : limits
    categories ||--o{ recurring_transactions : classifies
    recurring_transactions ||--o{ recurring_applications : "has occurrences"
    clients |o..o{ audit_events : "logical client reference"
```

- Tables have `id` primary keys except `users_roles`, whose composite primary key joins users to roles. `users.client_id` is unique. A financial row references its client and category by foreign key. Shared categories have a null owner.
- Budgets are unique per client, category, month and year. Each recurring application is unique per template and due date. Separating categories, role membership and occurrence history keeps shared data in one place.
- Expense and income indexes cover client/date and client/category queries. Audit events store optional client and entity IDs as historical metadata. These audit IDs have no foreign-key constraint.
- The application derives ownership from the authenticated principal and includes it in private record lookups and aggregates. [SQL migrations](src/main/resources/db/migration) · [Database design](docs/DATABASE_DESIGN.md)

## Financial calculations

| Measure | Calculation |
| --- | --- |
| Net balance | Total income − total expenses |
| Savings rate | Net balance ÷ total income × 100, when income is positive |
| Budget utilization | Actual category spending ÷ allocated monthly budget × 100 |
| Remaining budget | Allocated budget − actual category spending |
| Month-over-month balance change | (Current balance − previous balance) ÷ previous balance × 100, when the previous balance is positive |

Money is stored as `DECIMAL(12,2)` and calculated with Java `BigDecimal`. Percentages round to two decimal places using `HALF_UP`. An undefined ratio displays **N/A**. A negative remaining budget gives the amount overspent.

Database sums, counts and category groupings use the signed-in client's records. A month includes midnight on the first day and excludes midnight on the first day of the next month. A full-month comparison uses the entire previous month, including its final day. Budget utilization below 80% is **On track**, 80% through 100% is **Approaching limit**, and above 100% is **Over budget**. [Calculation rules](docs/FINANCIAL_CALCULATIONS.md)

## Security

- Spring Security authenticates sessions, checks CSRF tokens on form submissions and invalidates the session on logout. Passwords use BCrypt hashes. A password change requires the current password.
- Bean Validation checks DTOs on the server. Client IDs come from the authenticated principal. Repository queries bind parameters, constrain private records by owner and use allowlisted ledger sort fields.
- CSV exports share the ledger filters, quote text, escape embedded quotes and prefix formula-like text with an apostrophe. MySQL credentials are supplied through the process environment. Public demo accounts are restricted to the local demo profile.

## Technology stack

| Layer | Implementation |
| --- | --- |
| Language | Java, compiled for Java 17 |
| Backend | Spring Boot 4.0.10 and Spring MVC |
| Security | Spring Security 7.0.9 and Jakarta Bean Validation |
| Persistence | Spring Data JPA 4.0.9 and Hibernate ORM 7.2.25.Final |
| Database | MySQL with Connector/J 26.10.0, embedded H2 2.4.240 |
| Frontend | Thymeleaf 3.1.7.RELEASE, Bootstrap 5.3.9, HTML, CSS and JavaScript |
| Migrations | Flyway 11.14.1 |
| Build | Apache Maven 3.10.3 via Maven Wrapper 3.3.4 |
| Testing | JUnit Jupiter, Spring Boot Test, MockMvc and in-memory H2 |
| Version control | Git and GitHub |

## Project structure

```text
.mvn/wrapper/                       Maven distribution configuration
mvnw, mvnw.cmd, pom.xml             Build entry points and dependencies
src/main/java/com/fintrack/
  config/, security/               Application configuration, demo fixtures and authentication
  controller/, dto/                 MVC endpoints, validated forms and reporting models
  service/                          Financial calculations and transactional operations
  entity/, repository/              JPA entities, owner-scoped queries and projections
  exception/, util/                Error handling and financial display formatting
src/main/resources/
  application*.yml                 Shared settings and database profiles
  db/migration/                    Versioned SQL migrations and reference data
  templates/, static/              Thymeleaf views, styles, scripts and vendor assets
src/test/                          Automated tests and isolated test configuration
scripts/                           Live HTTP verification script
docs/                              Guides, verification record and screenshots
```

## Testing and verification

The latest recorded H2 run was on **12 December 2026**. All **41 tests passed**, with zero failures, errors or skips. Maven built the executable JAR. Five Flyway migrations applied successfully, and Hibernate validated the schema.

Both demo accounts signed in successfully. For each account, monthly report totals reconciled with CSV exports across three months. All eleven application tables had identical fingerprints before and after an ordinary restart. Seed tests verified idempotency and preservation of intentional deletions. [Verification record and remaining checks](docs/PROGRESS.md)

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd clean package
```

## Architectural decisions

- **One deployable application.** A server-rendered monolith keeps forms, security and financial rules within one request and transaction model.
- **A relational ledger.** MySQL's target schema expresses ownership, shared categories and duplicate-occurrence constraints. Spring Data repositories centralize access. Aggregate queries let the database calculate totals without loading every entry into Java.
- **Reproducible environments.** Profiles select the database and Flyway versions its schema. All profiles use the same Java monetary logic and `BigDecimal` rounding rules.

## Roadmap

- Verify the native MySQL profile using a local MySQL installation.
- Complete browser checks for delete confirmation, keyboard focus and responsive forms.
- Extend regression coverage as new cases arise. Optional email verification, password recovery and deployment hardening are planned for a later phase. [Project plan](PLAN.md)

## Author

Aditya Kumar · [GitHub profile](https://github.com/git-aditya-1)

## License

Copyright (c) 2026 Aditya Kumar. FinTrack's original code is distributed under the [MIT License](LICENSE). Third-party components retain their respective licenses and copyright notices. [Third-party notices](THIRD_PARTY_NOTICES.md)
