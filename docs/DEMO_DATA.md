# Synthetic demo data

The default demo profile uses persistent H2. Public demo accounts are `demo.asha` / `demo.asha-local` and `demo.dev` / `demo.dev-local`. Existing BCrypt hashes survive startup.

| Data per account after this expansion | Asha | Dev |
| --- | --- | --- |
| Expenses | 40 | 40 |
| Income entries | 10 | 10 |
| Custom expense categories | 2 | 2 |
| Monthly budgets | 6 | 6 |
| Recurring templates | 5 | 5 |

Shared defaults remain the original five income and nine expense categories. New accounts do not receive demo financial records.

The three reporting months are December, November and October 2026 for this workspace. Existing first-stage data plus additive profile examples produce 14 expenses and four incomes in December, and 13 expenses and three incomes in each preceding month. On a fresh database, dates are relative to initial startup.

Asha has salary, freelance projects, rent, groceries, utilities, education and shopping. Dev has freelance and business income, transport, food, entertainment, healthcare and shopping. Descriptions and amounts are fictional.

Each account has Studio supplies at 126%, Weekend outings at 90%, several categories below 80%, and Other Expenses at 0% spending. Newly seeded original limits derive from fixture amounts and target ratios. Existing limits are preserved. Each account has a due monthly income template, monthly expense templates and an upcoming weekly expense template.

The initializer and expansion components are restricted to `demo & !mysql & !prod & !test`. Versioned client audit markers commit in the same transaction as their fixtures. Ordinary restarts skip completed versions. Editing or deleting financial rows does not cause them to be reseeded. The Phase 2 expansion adds new entries without changing earlier rows.

Two additional synthetic QA accounts were created during live verification and kept in that local database to preserve the manually applied test occurrence and its audit history. A new demo installation seeds the two public demo accounts. [Verification results](PROGRESS.md)
