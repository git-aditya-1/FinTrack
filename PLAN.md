# FinTrack plan

## Phase 2 status

Registration and login lead to an owner-scoped dashboard, expense and income ledgers, category and budget management, recurring templates, reports and account settings. MySQL is the target database. Persistent H2 powers the verified standalone demo, including three months of financial history for both demo accounts. The Maven build and 41 automated tests passed on H2.

The remaining acceptance work is browser verification of the corrected delete confirmation and a final accessibility and responsive-layout pass. Use disposable records in a synthetic account for the dialog check. The implementation and verification record includes the data restoration, restart comparison and screenshots. [Phase 2 report](docs/PROGRESS.md)

## Future work

- Run the configured MySQL profile against a native server and verify migrations, schema validation and financial workflows.
- Complete the remaining browser checks and add regression coverage for the revised confirmation flow.
- Consider email verification, password recovery and further deployment hardening in Phase 3.
