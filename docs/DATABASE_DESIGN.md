# Database design

MySQL is the target database for the relational model. Five Flyway migrations define eleven application tables and seed shared reference data. The migrations and Hibernate schema validation have run successfully on H2 in MySQL compatibility mode. Native MySQL verification is pending. [Migration scripts](../src/main/resources/db/migration)

| Table | Purpose |
| --- | --- |
| clients | Profile and financial ownership boundary |
| users | Unique normalized username, BCrypt hash, account state and client relationship |
| roles | Shared authorization roles |
| users_roles | User/role membership |
| categories | Shared defaults and active/inactive client-owned categories |
| expenses | Owner-scoped positive monetary outgoings |
| incomes | Owner-scoped positive monetary earnings |
| budgets | Unique client/category/month/year spending limits |
| recurring_transactions | User-applied financial templates |
| recurring_applications | Unique template/due-date occurrence ledger |
| audit_events | Minimal account, financial mutation and seed-version audit metadata |

## Relationships and indexes

Each user references one client through a unique, mandatory foreign key. A user can have several roles and a role can belong to several users. The composite primary key of `users_roles` makes each membership unique. Client email, username and role name each have a separate unique constraint.

Each expense, income entry, budget and recurring template references one client and one category. The ledger tables have composite indexes on `(client_id, date_time)` and `(client_id, category_id)` for owner-scoped date and category queries. Positive amounts use `DECIMAL(12,2)`, ledger timestamps use `DATETIME(6)` and recurring due dates use `DATE`.

Each recurring application references a template. Its unique `(recurring_id, due_date)` pair identifies one occurrence. Audit records keep a nullable client ID and an entity type and ID as event metadata. These metadata columns have no foreign keys, so the audit trail can retain a reference to a deleted financial record. The audit index covers `(client_id, created_at)`.

## Integrity and ownership

Service queries include the authenticated client. Shared category mutation is rejected. Category names are checked case-insensitively within accessible type scopes, including inactive owned categories. The non-null owner database uniqueness constraint complements service validation. Shared NULL-owner defaults are deterministic migration seeds.

A budget's category must be an accessible expense category. Existing budgets are updated within their unique scope. Recurring application locks the owned template and writes its occurrence, financial record, audit event and next due date in one transaction. Applied templates retain their application history.

The `mysql` profile selects Connector/J. The demo database uses file-backed H2 at `data/fintrack.mv.db`, and the test profile selects isolated in-memory H2. Spring disables Open Session in View and validates the schema on startup for all three profiles. [Profile setup](SETUP.md)
