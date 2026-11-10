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

For a database smoke test, use `python manage.py check --database default` and
`python manage.py migrate --plan` before applying migrations. The task runner
must also verify `python manage.py spectacular --file schema.yml` and the
health endpoint at `http://127.0.0.1:8000/api/v1/health/`.

## Endpoints

- `GET /api/v1/health/` — non-sensitive health response
- `GET /api/schema/` — OpenAPI schema
- `GET /api/docs/` — Swagger UI

## Authentication decision

The foundation uses Django session authentication for browser clients. It keeps
credentials in HttpOnly cookies and uses Django CSRF protection for unsafe
requests. CORS and CSRF trusted origins are explicit environment settings.
This is appropriate for the two first-party websites; any future mobile client
needs a separately reviewed authentication design. Staff authorization will use
Django groups and permissions, never customer-supplied role fields.

Production uses `DJANGO_ENV=production`, requires a non-default secret and
allowed hosts, disables debug, enables secure cookies, HTTPS redirect and HSTS.
