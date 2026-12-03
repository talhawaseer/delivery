# 06 — System Architecture

## Logical architecture
```text
Customer browser ─────┐
                      ├── HTTPS ── Django REST API ── PostgreSQL
Admin browser ────────┘                  │
                                        └── File storage for product images
                                            and payment receipts
```

## Components
### Web
- React + TypeScript.
- Customer storefront and admin portal in one web application with separate route groups.
- React Router for navigation.
- TanStack Query or equivalent for server state.
- Tailwind CSS plus a consistent component system such as shadcn/ui (confirm exact setup in implementation issue).
- API client centralized in one module; no ad hoc fetch calls scattered through features.

### Backend
- Python + Django + Django REST Framework.
- Domain apps organized by business capability.
- Business rules in service/domain functions, not only in views.
- Serializers validate input; permissions enforce access; database constraints protect invariants.
- OpenAPI schema generated and maintained as API contract.

### Database
- PostgreSQL.
- Django migrations committed to Git.
- Use database transactions for order creation, stock changes and payment state transitions where needed.

### Hosting
- Cloud VPS target.
- Hosted environment must use HTTPS, environment-based secrets, restricted database access, backups and application logs.
- USD 100 initial budget: validate VPS, domain, storage, backup and email costs before selecting providers.

## Suggested Django apps
- `accounts`: authentication, profile, staff permissions.
- `catalog`: categories, products, images.
- `inventory`: stock and stock movements.
- `cart`: cart and cart items if persisted server-side.
- `orders`: order, order item snapshots, status history.
- `deliveries`: delivery zones, time slots, rider assignment and delivery records.
- `payments`: payment methods, receipt uploads, verification.
- `promotions`: promotions and discount calculation.
- `reports`: staff reporting.
- `common`: shared utilities and base models.

## Architecture constraints
- Backend is the authority for business data and decisions.
- Web client must not connect directly to PostgreSQL.
- Do not duplicate business calculations in React.
- Keep API versioned under `/api/v1/`.
- Do not introduce microservices for this MVP.
- Avoid premature abstractions and unnecessary packages.
