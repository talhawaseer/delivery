# Django API

The backend is a modular Django REST Framework monolith. Domain apps are
intentionally initialized without speculative business tables; each later task
owns its models, migrations, permissions and tests.

## Local setup

From `backend/`:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements-dev.txt
Copy-Item .env.example .env
python manage.py migrate
python manage.py test
ruff check .
python manage.py runserver
```

Use Python 3.12 and PostgreSQL 17 for the supported local setup. PostgreSQL
must be running and `DATABASE_URL` in `.env` must point to the development
database. Do not commit `.env`. SQLite is not a supported substitute for
runtime or migration acceptance testing.

The database named in `DATABASE_URL` must exist before running migrations. For
a new local development database, first verify the name is absent, then create
it using the PostgreSQL role configured in `DATABASE_URL` (for example,
`createdb homedelivery` when using the repository's example name). Do not drop
or recreate an existing database as a recovery shortcut.

For a database smoke test, use `python manage.py check --database default` and
`python manage.py migrate --plan` before applying migrations. The task runner
must also verify `python manage.py spectacular --file schema.yml` and the
health endpoint at `http://127.0.0.1:8000/api/v1/health/`.

## Endpoints

- `GET /api/v1/health/` — non-sensitive health response
- `GET /api/schema/` — OpenAPI schema
- `GET /api/docs/` — Swagger UI

## Authentication decision

Customer API authentication uses Django database-backed sessions; no JWT or OAuth
token endpoint is used. The customer endpoints are:

- `GET /api/v1/auth/csrf/` — set/readiness bootstrap for the CSRF cookie.
- `POST /api/v1/auth/register/` — create a regular customer from `email` and
  `password`; Django password validators and hashing are used.
- `POST /api/v1/auth/login/` — verify customer email/password and establish a
  Django session.
- `GET /api/v1/auth/session/` — report whether a customer session is current.
- `POST /api/v1/auth/logout/` — CSRF-protected server session invalidation.

Login, registration and logout require a CSRF cookie plus `X-CSRFToken`. The
session cookie is HttpOnly and SameSite=Lax; production sets both session and
CSRF cookies Secure and requires HTTPS. Login is throttled at 5 requests/minute
and registration at 3 requests/hour using DRF scoped throttles. The default
cache is process-local, so production multi-worker deployments must configure a
shared Django cache for consistent rate limits. CORS and CSRF trusted origins
remain explicit environment settings. Staff authorization uses Django groups
and permissions, never customer-supplied role fields. Guest checkout and guest
order lookup remain independent of customer authentication.

Production uses `DJANGO_ENV=production`, requires a non-default secret and
allowed hosts, disables debug, enables secure cookies, HTTPS redirect and HSTS.
