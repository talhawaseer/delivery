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
