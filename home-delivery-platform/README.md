# Home Delivery Platform

Monorepo scaffold for a single-business home-delivery MVP.

## Applications
- `android/` — native Android app (Kotlin, Jetpack Compose, Gradle)
- `web/` — React + TypeScript web storefront and admin interface
- `backend/` — Django + Django REST Framework API
- `docs/` — product, architecture, API and delivery documentation
- `infra/` — local development and deployment configuration

## Suggested MVP boundaries
- One business/store
- Customer ordering on Android and web
- Admin manages catalogue, orders, stock and delivery status
- Cash on delivery
- Delivery assignment/status managed by admin
- No rider app, live GPS tracking, online payment gateway or marketplace in v1

## Local development
See `docs/DEVELOPMENT.md`. Add environment-specific secrets to local `.env` files;
never commit secrets.

## Source of truth
The Django API and PostgreSQL database own business rules and persisted data.
Clients must not be trusted to calculate final prices, authorize roles, or
determine stock availability.
