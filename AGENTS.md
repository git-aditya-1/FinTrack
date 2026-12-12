# FinTrack working rules

- Use persistent H2 for development and live verification and isolated in-memory H2 for automated tests.
- Preserve existing records, demo accounts, passwords and Flyway migrations. Never reset the demo database to resolve an error.
- Keep MySQL as the target deployment database and preserve the `mysql` profile and Connector/J. Native integration verification is pending. The H2 demo requires no cloud database or external credentials.
- Follow Controller → Service → Repository separation with constructor injection.
- Keep financial logic in Java, use BigDecimal for money and appropriate Java temporal types.
- Bind validated DTOs, enforce authenticated ownership and parameterize data queries. Allowlist sorting.
- Keep CSRF, BCrypt, Hibernate schema validation and disabled OSIV.
- Keep secrets outside source, documentation and logs. Never render passwords back into forms.
- Use transactional financial mutations and occurrence uniqueness for recurring templates.
- Keep changes understandable and verify behavior using meaningful tests.
- Record only actual test, build and live verification results in documentation.
- Preserve idempotent seed markers and intentional user edits or deletions.
- Do not commit or push without approval.
- Keep Phase 3 recovery, email and deployment hardening outside Phase 2.
