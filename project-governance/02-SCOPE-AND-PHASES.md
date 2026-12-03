# 02 — Scope and Phases

## Phase 1 — Academic demonstration MVP
Platforms:
- Customer website.
- Admin website.
- Django REST API.
- PostgreSQL.

Categories: groceries and food only.

Operational model:
- Company centrally manages catalogue and inventory records.
- Company coordinates supplier sourcing outside the application.
- Admin manually assigns company rider details to an order.
- No rider login or rider-facing application.
- Status-only delivery visibility; no live location.

Payments:
- COD.
- Bank transfer with receipt upload and manual admin verification.

## Phase 2 — Pilot planning
Potential scope:
- Native Android customer app.
- Rider and admin Android capabilities, if confirmed by product owner.
- Real customer onboarding and operational support.
- Production monitoring, backups, incident response and security review.
- Additional product categories only after separate approval and regulatory review.
- Potential notifications and integrations after cost/benefit review.

Phase 2 is not automatically authorized by this document. Create a separate approved scope, budget and launch-readiness checklist.

## Schedule reality check
At four hours per day for 2–3 weeks, the available effort is approximately 56–84 hours per developer if working every day. With two people, coordination, review and learning time reduce effective build capacity. Treat the date as a demonstration target. Cut features rather than weakening security, data integrity or testing.

## MVP priority order
1. Product catalogue and admin catalogue management.
2. Cart and server-calculated checkout.
3. Order creation and order status.
4. Admin order operations and rider assignment fields.
5. COD and receipt-based bank transfer verification.
6. Delivery zone/category pricing and whole-order minimum.
7. Promotions are deferred from initial checkout and require a separate owner-approved task with documented rules.
8. Basic reporting if time remains.
