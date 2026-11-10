# Django API

The backend is a modular Django REST Framework monolith. Domain apps are
intentionally initialized without speculative business tables; each later task
owns its models, migrations, permissions and tests.

## Local setup

From `backend/`:

```powershell
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
Copy-Item .env.example .env
python manage.py migrate
python manage.py test
python manage.py runserver
```

PostgreSQL must be running and `DATABASE_URL` in `.env` must point to the
development database. Do not commit `.env`.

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
