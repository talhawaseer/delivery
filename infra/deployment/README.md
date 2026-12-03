# Task 010: Local Demo Deployment Runbook

## Scope and status

This is a repeatable local demonstration, not public hosting or production
customer service. No public tunnel is used. Use synthetic records only;
checkout/order creation and payment processing are not implemented.

The local stack is React/Vite Preview on `localhost:4173`, proxying `/api`,
`/admin/login` and `/static` to Django on `localhost:8000`. PostgreSQL 17 listens
only on `127.0.0.1:5434`. The isolated cluster uses PostgreSQL trust
authentication over a loopback-only TCP listener; do not change its
authentication configuration without testing the change. Django uses
`DEBUG=False`, secure session/CSRF cookies and its production settings module. The proxy marks backend
requests as HTTPS, while the browser uses loopback `localhost`.

## Prerequisites

- Windows, Python environment at `backend/.venv`, Node/npm and `web/package-lock.json`.
- PostgreSQL 17 client/server binaries at `C:\Program Files\PostgreSQL\17\bin`.
- The existing isolated PostgreSQL cluster at
  `%LOCALAPPDATA%\Temp\delivery-demo-pg-73af3eaf9c8f4587a305da624525e4f8`.
- A current-user-only demo credential file at `%TEMP%\delivery-demo-operator.txt`.
  It contains the synthetic `demo_operator` password. Do not print, commit or
  share it. If absent, create a new staff user and store its password outside
  the repository with a user-only ACL.

## Environment configuration

In the Django terminal, from the repository root, set:

```powershell
$env:DJANGO_SETTINGS_MODULE = 'config.settings.production'
$env:DEBUG = 'False'
$env:SECRET_KEY = (backend\.venv\Scripts\python.exe -c "import secrets; print(secrets.token_urlsafe(50))")
$env:ALLOWED_HOSTS = 'localhost,127.0.0.1'
$env:DATABASE_URL = 'postgresql://postgres@127.0.0.1:5434/homedelivery_demo'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:4173'
$env:CSRF_TRUSTED_ORIGINS = 'http://localhost:4173'
```

The signing key is generated into the process environment and is not written to
the repository. The demo database has no password because its isolated cluster
uses local trust authentication; its socket is loopback-only. Never bind this
cluster to a LAN or public interface.

The frontend API base defaults to same-origin `/api/v1`, so the production
build does not contain backend secrets or a separate API hostname.

## Start and verify

Start the isolated PostgreSQL cluster if it is stopped:

```powershell
$pgData = Join-Path $env:LOCALAPPDATA 'Temp\delivery-demo-pg-73af3eaf9c8f4587a305da624525e4f8'
$pgBin = 'C:\Program Files\PostgreSQL\17\bin'
& "$pgBin\pg_ctl.exe" start -D $pgData -o '-h 127.0.0.1 -p 5434' -w
& "$pgBin\pg_isready.exe" -h 127.0.0.1 -p 5434 -U postgres
```

In the configured Django terminal, run the deliberate release checks and
migrations, collect static files, then start Django bound to loopback:

```powershell
backend\.venv\Scripts\python.exe -m pip install -r backend\requirements.txt
backend\.venv\Scripts\python.exe backend\manage.py check --database default
backend\.venv\Scripts\python.exe backend\manage.py check --deploy
backend\.venv\Scripts\python.exe backend\manage.py makemigrations --check --dry-run
backend\.venv\Scripts\python.exe backend\manage.py migrate --noinput
backend\.venv\Scripts\python.exe backend\manage.py collectstatic --noinput
backend\.venv\Scripts\python.exe backend\manage.py runserver 127.0.0.1:8000 --noreload
```

In a second terminal, from `web/`, install from the lockfile, build, and serve
the production build:

```powershell
npm.cmd ci
npm.cmd run build
npm.cmd run preview
```

The preview server binds to `127.0.0.1:4173`. Open
`http://localhost:4173/` for the customer website and
`http://localhost:4173/admin/orders` for staff order management. Django's
login form is proxied at `http://localhost:4173/admin/login/`; sign in with the
synthetic staff credentials from the protected temp file. API authorization is
enforced on the server. A customer/non-staff session must receive 403 from
`/api/v1/admin/orders/`.

Use these health and static checks:

- `http://localhost:4173/api/v1/health/` (HTTP 200 through the same-origin proxy)
- `http://localhost:4173/api/schema/` (OpenAPI schema)
- `http://localhost:4173/static/admin/css/base.css` (Django admin CSS via WhiteNoise)

Do not use a direct HTTP request to Django's port for the health check: hosted
security settings redirect requests that are not marked HTTPS. The local Vite
proxy supplies the configured forwarded-protocol header.

## Stop and restart

Stop Django and Vite Preview with Ctrl+C in their respective terminals. To stop
the PostgreSQL cluster:

```powershell
& "$pgBin\pg_ctl.exe" stop -D $pgData -m fast
```

Restart by repeating the PostgreSQL start command, reapplying the environment
variables in a fresh Django terminal, running the service start command, then
starting Vite Preview. A newly generated Django secret invalidates existing
sessions; sign in again after restart.

## Backup and restore

Create a custom-format backup outside the repository and restore it into a
separate temporary database. These commands target only the local demo cluster:

```powershell
$backup = Join-Path $env:TEMP 'delivery-demo-backup-restore.dump'
& "$pgBin\pg_dump.exe" -h 127.0.0.1 -p 5434 -U postgres -Fc -f $backup homedelivery_demo
& "$pgBin\createdb.exe" -h 127.0.0.1 -p 5434 -U postgres homedelivery_restore_verify
& "$pgBin\pg_restore.exe" -h 127.0.0.1 -p 5434 -U postgres -d homedelivery_restore_verify --exit-on-error $backup
& "$pgBin\psql.exe" -h 127.0.0.1 -p 5434 -U postgres -d homedelivery_restore_verify -Atc "select count(*) from catalog_product;"
```

Compare the restored counts for categories, products, users and inventory to
the source database. To verify application connectivity, temporarily set
`DATABASE_URL` to `postgresql://postgres@127.0.0.1:5434/homedelivery_restore_verify`
and run `manage.py check --database default`; then restore the original URL.
Only after verification, remove the isolated test database with:

```powershell
& "$pgBin\dropdb.exe" -h 127.0.0.1 -p 5434 -U postgres homedelivery_restore_verify
```

Never run that command against `homedelivery_demo` or any other cluster.

## Rollback and limitations

Application rollback is stopping the Django and Vite foreground processes with
Ctrl+C; this was exercised during verification. For code rollback, first review
`git diff -- backend/config/settings/production.py backend/requirements.txt web/vite.config.ts infra/deployment/README.md`
and reverse only the Task 010 hunks in those files. Do not run `git reset --hard`,
`git clean`, or a broad `git restore`; those could discard unrelated
working-tree changes. Task 010 adds no database migration. Preserve the backup
before any deliberate removal of this temporary cluster. No database or
working-tree cleanup is part of the normal application rollback.

### Isolated code rollback verification (2026-11-24)

This rollback was exercised in a detached temporary worktree, not in the
original working tree. Known-good commit: `196ed61d0eccc5e77871ea3f302418e70fa05234`.
A harmless storefront heading change was committed as simulated release
`4f47823299daa08f32e829c186ee7ce8cd3cee0c`; `git revert --no-edit
4f47823299daa08f32e829c186ee7ce8cd3cee0c` created rollback commit
`5a99b05f41ad382ff1509515a18438285d1b104c`. The restored source tree matched
the known-good tree (`git diff --exit-code 196ed61d0eccc5e77871ea3f302418e70fa05234 HEAD --` returned 0).

The worktree was created with `git worktree add --detach <temp-worktree>
196ed61d0eccc5e77871ea3f302418e70fa05234`. It used a separate database,
`homedelivery_task010_rb_196ed61`, on the loopback-only PostgreSQL cluster and
one synthetic category/product/stock row. Before and after rollback, the
customer page and product API rendered, health returned 200, and anonymous
admin API access returned 403. After rollback, the production build and 9
frontend tests passed; 47 backend tests passed. `check --deploy`, migration
consistency and a headless Chromium health/catalogue smoke check also passed.
The isolated services were stopped, only that test database was dropped, and
the clean temporary worktree was removed. The original worktree and its
uncommitted unrelated files were not modified by the rollback exercise.

The demo has no persistent monitoring, scheduled backups, production WSGI
server, remote media storage or media upload workflow. WhiteNoise serves
collected static assets only. Monitor process availability, HTTP errors,
authentication failures, database availability and disk use while presenting.
Logs must not contain passwords, session tokens, receipt contents or
unnecessary personal data. No public tunnel is used; checkout and order
creation remain unavailable.

## VPS backend deployment

The repository includes `delivery-backend.service` and
`delivery.vexel.pk.Caddyfile` for the controlled server deployment. The
installed service uses Gunicorn on `127.0.0.1:8024`, a dedicated `delivery`
Unix account, and a dedicated PostgreSQL database. Caddy terminates HTTPS,
serves the built React app from `web/dist`, and proxies API, Django login,
static, and media routes to the backend. It does not file-serve
`backend/media/` because uploaded bank receipts must not be public files.

The release sequence is: create the database and `/etc/delivery/backend.env`,
install dependencies, run `check --deploy`, `migrate --noinput`,
`collectstatic --noinput`, build the web app with `npm ci && npm run build`,
validate and reload systemd/Caddy, then verify
`https://delivery.vexel.pk/`, `/api/v1/health/`, and `/api/schema/`. The environment
must set `DJANGO_ENV=production`, `DEBUG=False`, a generated `SECRET_KEY`,
`ALLOWED_HOSTS=delivery.vexel.pk`, and both CORS/CSRF origins to
`https://delivery.vexel.pk`.

Before DNS is live, validate the origin locally with a Host header and use
`curl --resolve delivery.vexel.pk:443:127.0.0.1 https://delivery.vexel.pk/...`
only after Caddy has obtained the certificate. Back up the PostgreSQL database
before future releases; rollback is to stop/disable the new systemd unit,
restore the prior Caddyfile backup, and restore the database only if a release
included a reversible data migration. The deployment issue must record the
backup path, migration output, verification results, and any DNS/certificate
limitation.
