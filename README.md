# Home Delivery Platform

Phase 1 monorepo for a managed local delivery service:

- `backend/` — Django and Django REST Framework API
- `web/` — React and TypeScript customer/admin application
- `android/` — reserved for the owner-approved Phase 2 Android scope
- `docs/` — technical development and API documentation
- `project-governance/` — approved product, security, QA and AI-agent rules
- `decisions/` — architecture decision records
- `infra/` — deployment and container documentation
- `scripts/` — repeatable developer tasks
- `templates/` — issue and review templates

## Documentation order

Read [`AGENTS.md`](AGENTS.md), then [`project-governance/README.md`](project-governance/README.md) and the applicable module instructions before making changes.

The current product baseline is the Phase 1 web MVP: groceries and food, Django REST API, PostgreSQL, COD and manually verified bank-transfer receipts. Minimum order, tax, Other-zone fees, fixed delivery days/slots and cancellation/refund fields are staff-managed application settings. Guest email and stock restoration are deferred from this version.
