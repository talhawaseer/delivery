# Backend Agent Instructions

Applies to `backend/`.

- Stack: Python, Django, Django REST Framework, PostgreSQL.
- Organize code by business domain; keep a modular monolith.
- Use serializers for input/output validation, permissions for authorization, and service/domain functions for business operations.
- Use database constraints in addition to application validation.
- Customer querysets must be scoped to the authenticated owner.
- Default deny for protected endpoints.
- Recalculate all totals on the server from current authoritative data.
- Use Decimal for currency.
- Create order + item snapshots transactionally.
- Handle stock and slot capacity concurrency safely.
- Keep order status and payment status separate.
- Record status and payment verification audit trails.
- Validate file uploads by content, size and allowed formats; use safe storage.
- Keep secrets in environment variables; production `DEBUG=False`.
- Configure CORS narrowly and CSRF correctly for the chosen auth mechanism.
- Maintain OpenAPI schema and API tests.
- Migrations may be created autonomously, but must be reviewed for data-loss risk, tested and documented.
- Never add prescription/OTC medicines or general merchandise to Phase 1.
