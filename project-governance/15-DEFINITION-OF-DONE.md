# 15 — Definition of Done

A GitHub Issue is done only when all applicable items are satisfied:

## Requirements
- Scope and acceptance criteria are clear.
- No unresolved business decision has been silently invented.
- Phase boundary is respected.

## Implementation
- Code follows the relevant `AGENTS.md`.
- Business logic is enforced on the backend.
- Permissions are enforced server-side.
- Error/loading/empty states are implemented where applicable.
- No secrets or real personal data are committed.

## Quality
- Formatter/linter passes where configured.
- Relevant unit/API/frontend tests pass.
- Build passes.
- New critical logic has regression tests.
- Manual checks are recorded for UI changes.

## Data and security
- Migrations are committed and tested.
- Data integrity and rollback implications are documented.
- Authentication and authorization behavior is tested.
- Uploads and user inputs are validated.

## Delivery
- Documentation/API schema updated.
- GitHub Issue linked to commit/PR.
- Summary, test results, limitations and follow-ups recorded.
- No claim of completion without evidence.
