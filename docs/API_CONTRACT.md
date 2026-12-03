# API contract

Keep endpoint names, request/response schemas and error formats documented here
or in the generated OpenAPI document.

Initial resources:
- Auth and customer profile
- Categories and products
- Cart
- Orders and order items
- Staff inventory and order operations

Use consistent pagination and validation error responses. Do not expose Django
model internals directly as an accidental public API contract.

## Catalogue foundation

Public customer reads:

- `GET /api/v1/categories/`
- `GET /api/v1/categories/{id}/`
- `GET /api/v1/products/`
- `GET /api/v1/products/{id}/`

These endpoints return only active categories and products whose categories are
active. Customer product responses expose name, description, Decimal PKR price,
image reference and category display fields; administrative fields such as SKU
and active flags are not exposed.

Staff management endpoints:

- `GET|POST /api/v1/admin/categories/`
- `GET|PATCH|PUT|DELETE /api/v1/admin/categories/{id}/`
- `GET|POST /api/v1/admin/products/`
- `GET|PATCH|PUT|DELETE /api/v1/admin/products/{id}/`

Staff routes require Django model permissions. Category types are limited to
`grocery` and `food`; active products cannot use inactive categories.

## Inventory foundation

Inventory is currently manual staff management only. No order, checkout,
reservation, release, cancellation or failed-delivery stock lifecycle is
implemented until the owner resolves the related TBD policies.

- `GET /api/v1/admin/inventory/`
- `GET /api/v1/admin/inventory/{id}/`
- `POST /api/v1/admin/inventory/adjust/`
- `GET /api/v1/admin/inventory-adjustments/`

The adjustment request contains `product`, non-zero `quantity_delta` and a
reason. The backend locks the product/stock rows, rejects a negative resulting
balance, updates the balance transactionally and records the actor, timestamp,
reason and before/after quantities in an immutable audit record. These routes
require the corresponding Django model permissions.

## Cart foundation

Guest carts are browser-local and are not represented by backend records.
Authenticated customer carts are one-to-one with the authenticated user and
are persisted in PostgreSQL. Every cart endpoint derives ownership from the
authenticated session; no customer-supplied owner ID is accepted.

- `GET|DELETE /api/v1/cart/`
- `POST /api/v1/cart/validate-item/` for stateless guest product/stock validation
- `POST /api/v1/cart/items/` with `product_id` and desired `quantity`
- `PATCH|DELETE /api/v1/cart/items/{id}/`
- `POST /api/v1/cart/merge/` with guest item identifiers and quantities

Cart operations validate the current catalogue state and current inventory
quantity but never reserve, deduct or release stock. Responses calculate an
informational subtotal from current backend prices and mark changed prices with
`price_changed`; cart subtotal is not a final order total. Merge conflicts
return HTTP 409 with explicit per-product conflicts and leave the server cart
unchanged.

## Order foundation

The order domain currently exposes authenticated, read-only order retrieval:

- `GET /api/v1/orders/`
- `GET /api/v1/orders/{public_reference}/`

Customers can retrieve only their own orders. Staff require the Django
`orders.view_order` permission to retrieve all orders. Public order references
are non-sequential and order items retain product, SKU, category, price and
quantity snapshots. Order creation is intentionally not exposed yet.

Order status definitions and attributable status history are implemented for
the documented workflow. Status changes are available only to authenticated
staff with `orders.change_order` through internal service code; customers
cannot change status through the API.

Checkout activation remains blocked pending owner decisions for delivery fees,
minimum order thresholds, stock lifecycle, delivery slots, guest order access,
tax/pricing treatment and promotions. No order operation reserves, deducts or
releases inventory.

## Admin order operations

Admin order endpoints require an authenticated staff user with explicit Django
permissions. Customer accounts and anonymous users are denied.

- `GET /api/v1/admin/orders/` — paginated list, newest first. Supports
  `status`, `search` (public reference), `payment_method`, `created_after` and
  `created_before` (`YYYY-MM-DD`) query filters.
- `GET /api/v1/admin/orders/{public_reference}/` — full operational detail,
  including immutable snapshots, status history and rider assignment history.
- `POST /api/v1/admin/orders/{public_reference}/transition/` — requires
  `orders.change_order` or `deliveries.change_delivery_status`; accepts a
  documented next status and optional reason.
- `POST /api/v1/admin/orders/{public_reference}/assign-rider/` — requires
  `deliveries.assign_rider`; accepts rider name and contact number and records
  the authenticated staff actor and assignment history.

Rider details are operational records only. No rider account, portal, GPS or
automated dispatch is created. Cancellation/reversal transitions remain
unavailable because their business policy is unresolved.
