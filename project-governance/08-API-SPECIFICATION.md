# 08 — API Specification

## Conventions
- Prefix: `/api/v1/`.
- JSON request/response unless file upload is required.
- Consistent pagination, filtering and validation error format.
- Use OpenAPI as the contract; generate/update it with backend changes.
- Do not expose Django model internals accidentally.

## Candidate endpoint groups
### Public/customer
- `GET /categories/`
- `GET /products/`
- `GET /products/{id}/`
- `GET /products/?search=<text>&category=<slug>` (optional case-insensitive search/filter; search checks product name, SKU, description and category name; category is an exact slug match; results remain ordered by name then ID and use standard pagination; search is limited to 100 characters)
- `POST /auth/register/`
- `POST /auth/login/`
- `POST /auth/logout/`
- `GET|POST /addresses/`
- `GET|PATCH|DELETE /addresses/{id}/`
- `POST /orders/`
- `POST /orders/checkout/` (guest or authenticated checkout; server recalculates item prices, configured zone fees, configured tax and minimum order; accepts an idempotency key)
- `POST /orders/guest-lookup/` (requires public reference and order phone)
- `GET /orders/` (authenticated user's own orders only)
- `GET /orders/{reference}/` (authorized owner or secure guest access mechanism)
- Guest order status access must verify both public reference and the order phone number; do not transmit the phone number in a URL. Add a rate-limited request endpoint when guest order APIs are implemented.
- `POST /orders/{reference}/payment-receipt/`
### Admin
- `GET|POST /admin/products/`
- `GET|PATCH /admin/products/{id}/`
- `GET|POST /admin/categories/`
- `GET|PATCH /admin/inventory/`
- `GET /admin/orders/` (staff with `orders.view_order`; supports `status`, `search`, `payment_method`, `created_after`, `created_before`, `page` and `page_size`; ordered newest first)
- `GET /admin/orders/{public_reference}/` (same permission; returns stored order snapshots, status history and rider assignment history)
- `POST /admin/orders/{public_reference}/transition/` (staff with `orders.change_order` or `deliveries.change_delivery_status`; body: `new_status`, optional `reason`; backend only accepts documented transitions and records actor/time/reason)
- `POST /admin/orders/{public_reference}/assign-rider/` (staff with `deliveries.assign_rider`; body: `rider_name`, `rider_phone`; validates contact format and audits every assignment/update)

Order status transitions currently supported by the backend are `placed -> confirmed|rejected`, `confirmed -> preparing`, `preparing -> ready_for_dispatch`, `ready_for_dispatch -> out_for_delivery`, and `out_for_delivery -> delivered|delivery_failed`. The API does not provide separate confirm/reject routes; these are transition requests. Cancellation/refund policy fields are staff-managed application settings; automated refund processing and stock restoration are deferred from this version. Public references, not database primary keys, identify admin order detail and action routes.
- `POST /admin/payments/{id}/verify/`
- `GET|POST /admin/delivery-zones/`
- `GET|POST /admin/delivery-fees/`
- `GET|PATCH /admin/settings/` (staff with the platform-settings permission; minimum order amount, tax enabled/rate and guest email requirement)
- `GET|POST /admin/settings/zones/`, `POST /admin/settings/fees/`, `GET|POST /admin/settings/slots/` (staff-configured zones, category fees and fixed delivery days/slots)
- `GET|POST /admin/promotions/`

Promotion endpoints are future scope and are not part of initial checkout. Add them only in a later owner-approved task with documented promotion rules.

These are candidate routes, not a finalized contract. Align endpoint names and payloads with the generated OpenAPI schema.

## Security requirements
- Enforce authorization in DRF permissions/querysets.
- Filter customer order querysets to the authenticated customer.
- Validate upload content, size and storage location.
- Rate-limit authentication, guest lookup and receipt upload endpoints.
- Protect cookie-authenticated unsafe requests with CSRF.
- Configure CORS narrowly to known frontend origins.
- Never put secrets or privileged tokens in browser bundles.
- Use idempotency/duplicate protection for order creation.
- Never trust client-supplied price, total, payment state, staff role or order status.

## Error handling
Return stable machine-readable error codes and human-readable messages. Do not return stack traces or database exception details in production.
