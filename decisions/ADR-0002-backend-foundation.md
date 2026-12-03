# ADR-0002: Django REST Framework backend foundation

- Status: Accepted
- Date: 2026-11-10
- Owner: Project owner

## Context

Phase 1 needs one backend for the customer and staff websites. The backend is
responsible for authentication, authorization, pricing, inventory, order state
and persistence. The first task should establish boundaries without inventing
unfinished business rules or speculative tables.

## Decision

Use a modular Django monolith with Django REST Framework and PostgreSQL. Keep
project configuration in `config/`, group future implementation by domain app,
and expose versioned routes below `/api/v1/`. Use a custom `accounts.User`
model from the first migration and Django groups/permissions for staff access.
Use Django session authentication with CSRF protection for the first-party
browser clients. Generate the OpenAPI contract with drf-spectacular.

## Alternatives considered

- Token authentication: deferred because the initial clients are first-party
  browser applications and cookie sessions provide a simpler CSRF-aware model.
- Separate services: rejected for the Phase 1 team and academic MVP scope.
- Speculative domain models: deferred until the related business rules are
  resolved and the implementation task is defined.

## Consequences

The websites must use CSRF-aware session requests and configured origins.
Future mobile authentication requires a separate security review. Domain apps
can evolve independently while sharing one transaction-capable database.
