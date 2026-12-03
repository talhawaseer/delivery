# 14 — Agent Permission and Approval Matrix

Selected policy: full technical autonomy. “No approval” means no per-action human approval is needed; documentation, tests and repository traceability remain mandatory.

| Activity | Agent authority | Required control |
|---|---|---|
| Read repository files | Allowed | Stay within project scope |
| Create/edit/refactor code | Allowed | Tests and task traceability |
| Install/update dependencies | Allowed | Explain purpose; review licenses/security; update lockfiles |
| Change database schema | Allowed | Migration, integrity tests, rollback/data-loss analysis |
| Modify authentication/security | Allowed | Permission tests, security notes, no weakening controls |
| Delete/rename files | Allowed | Check references; preserve needed history |
| Run local commands/tests | Allowed | Do not run destructive commands against real data |
| Create branches/commits/PRs | Allowed | Meaningful messages and issue linkage |
| Merge code | Allowed | Required CI/review gates must pass |
| Deploy demo/staging | Allowed | Release checklist and rollback plan |
| Deploy future production | Conditional | Only after human-approved Phase 2 scope and release gates exist |
| Change business requirements | Not allowed | Human owner decision required |
| Change pricing/fees/refund policy | Not allowed | Human owner decision required |
| Add product categories/regulated products | Not allowed | Human owner decision and compliance review |
| Spend money/create subscriptions | Not allowed | Human owner approval required |
| Contact customers/suppliers | Not allowed | Human authorization and approved workflow |
| Initiate real payments/refunds | Not allowed | Authorized human/business process |
| Use real personal/payment data in prompts | Not allowed | Use synthetic or properly sanitized data |

## Required release gates
- Build passes.
- Relevant automated tests pass.
- No known critical security regression.
- Migrations reviewed for data-loss risk and tested.
- Environment configuration verified.
- Rollback instructions available.
- Release notes/task report updated.

The agent may execute the technical work without pausing for human permission, but must not bypass these gates.
