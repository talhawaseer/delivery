# Android API compatibility report

Initial audit date: 2026-11-30
Latest local integration verification: 2026-12-03

## Confirmed backend contract

- Base prefix: `/api/v1/`
- Connectivity endpoint: `GET /api/v1/health/`
- Health response: `{ "status": "ok" }`
- OpenAPI schema: `GET /api/schema/`
- API documentation: `GET /api/docs/`
- Pagination: DRF page-number pagination with `count`, `next`, `previous` and `results`; default page size 25.
- Error envelope: `{"error":{"code":"...","detail":...}}`. Validation detail may be an object rather than a string.
- Authentication: Django database-backed sessions using `SessionAuthentication`; no JWT/OAuth token flow is used. Customer mutations require a Django CSRF token.
- Public read endpoints use anonymous access where explicitly configured. Protected endpoints use DRF permissions and must not be treated as UI-only restrictions.

## Android implementation boundary

Retrofit, OkHttp and Kotlin Serialization are centralized in `core/network`. Customer auth uses the same client and cookie jar; feature calls remain separate from UI code.

The bearer-token interceptor remains unused. Android persists only Django's `sessionid` and `csrftoken` cookies encrypted with an Android Keystore AES-GCM key.

## Local networking

- Emulator default: `http://10.0.2.2:8000/api/v1/`.
- Physical device: use `adb reverse tcp:8000 tcp:8000` and build with `-PapiBaseUrl=http://127.0.0.1:8000/api/v1/`.
- Cleartext HTTP is enabled only in the debug manifest. Release retains the HTTPS placeholder and does not enable a cleartext exception.
- Live development check: `GET http://127.0.0.1:8000/api/v1/health/` returned HTTP 200 with `{"status":"ok"}`.
- The running backend served an OpenAPI 3.0.3 YAML document from `/api/schema/`; an on-device check was not run because the only listed ADB device was offline.

## Catalogue audit

- `GET /api/v1/categories/` is public and paginated. Category fields are `id`, `name`, `slug`, and `category_type`.
- `GET /api/v1/products/` is public and paginated. Product fields are `id`, `name`, `description`, string `price`, `image_url`, `category_id`, `category_name`, `category_slug`, and `category_type`.
- Public querysets include only active categories and products belonging to active categories. No stock, inventory quantity, or availability field is exposed to customers.
- Categories do not expose images. Products may expose an optional URL in `image_url`; the Android UI has a missing/error fallback.
- No category filter query parameter is implemented. Android filters the products already loaded from the authoritative API for presentation only and does not claim complete server-side filtering.
- Product pagination uses `{count,next,previous,results}` with `page` and `page_size`; Android loads the first page and offers an explicit next-page action when `next` exists.
- The initial live catalogue request could not run because the configured local PostgreSQL database `homedelivery` did not exist. Task 015 created that previously absent development database, applied the existing migrations, and verified the actual endpoints against synthetic catalogue rows. See the Task 015 report below.

## Product details and search audit

- `GET /api/v1/products/{id}/` exists through the public DRF read-only router. The identifier is the integer product `id`, and the response uses the same public product serializer as the list endpoint.
- Product detail responses contain no additional customer fields beyond the list serializer: no stock, availability, SKU, or product gallery is exposed.
- Public product search is supported with optional `search` and `category` query parameters. `search` is case-insensitive over product name, SKU, description and category name; `category` is an exact case-insensitive category slug. Results are ordered by name then ID, use standard pagination, and reject search text longer than 100 characters.

## Gaps and follow-up

- Customer authentication contract implemented under [Issue #16](https://github.com/talhawaseer/delivery/issues/16): email/password registration, email/password login, session status, CSRF bootstrap and logout.
- `GET /api/v1/auth/csrf/` issues Django's CSRF cookie and returns `{"csrf_ready":true}`. `POST /api/v1/auth/register/` accepts `{email,password}` and returns `{id,email}` with 201; it creates a regular customer only. `POST /api/v1/auth/login/` accepts the same body and returns `{id,email}` with a Django session cookie. Invalid credentials return a generic 401 `invalid_credentials` error.
- `GET /api/v1/auth/session/` returns `{authenticated,user}` where `user` is either `{id,email}` or null. `POST /api/v1/auth/logout/` requires an authenticated customer and CSRF validation, returns `{logged_out:true}`, and invalidates the server session. Login and registration also require CSRF; bootstrap before each unsafe authentication request.
- Session cookies are HttpOnly, SameSite=Lax and Secure in production; production settings already enforce HTTPS. The CSRF cookie remains readable for the existing web client and is encrypted at rest alongside the session cookie on Android. Android sends `X-CSRFToken` and same-origin `Origin` headers. It validates session state on startup and app resume. No password or cookie is written to logs or plaintext preferences.
- Login is limited to 5 requests/minute and registration to 3 requests/hour using DRF scoped anonymous throttles. The default Django cache is process-local; production deployments with multiple workers must configure a shared cache for cross-worker rate-limit consistency.
- A case-insensitive unique constraint now applies to non-empty user emails. Before migration, the configured local development database was checked and contained zero duplicate non-empty email groups. Roll back with `python manage.py migrate accounts 0002` if needed; the migration adds only a constraint and removes no data.
- On 2026-12-03, a live local Django/PostgreSQL HTTP smoke test with a temporary synthetic account verified CSRF bootstrap, registration, login, authenticated session retrieval, logout, and unauthenticated session retrieval after logout. The account was deleted in cleanup. This did not exercise Android on a device; `connectedDebugAndroidTest` executed zero tests because ADB reported no connected devices.
- Guest checkout and guest order lookup remain available without authentication. The Android account flow does not gate browsing or guest purchase workflows. Customer account endpoints expose no staff role controls; staff users cannot log in through the customer endpoint.

## Task 015 — PostgreSQL and Android API verification (2026-12-01)

- PostgreSQL 17 service was running and accepting connections. Django failed because the configured `homedelivery` database did not exist; the repository had no local `.env`, so Django used its documented development fallback configuration. The empty database was created without dropping or resetting any database, then all existing migrations were applied. Catalogue rows added for integration were synthetic only.
- Verified schema generation from the running Django application. OpenAPI is 3.0.3 and contains `GET /api/v1/health/`, `GET /api/v1/categories/`, `GET /api/v1/categories/{id}/`, `GET /api/v1/products/`, and `GET /api/v1/products/{id}/` (plus protected admin write/list routes). Schema generation still reports pre-existing serializer/type-hint warnings and incomplete schemas for unrelated delivery, order and payment APIViews; catalogue paths are present.
- Live HTTP checks returned health `{"status":"ok"}`, paginated category/product responses, and product detail. Request parameters `page` and `page_size` work. Public category fields are `id`, `name`, `slug`, `category_type`; product fields are `id`, `name`, `description`, string `price`, `image_url`, `category_id`, `category_name`, `category_slug`, `category_type`. Test data returned one active grocery product and active grocery/food categories. No stock/availability field is exposed. Inactive products and products in inactive categories are excluded by the public queryset; catalogue API tests cover these rules.
- A probe using `?search=synthetic` returned the same unfiltered page. Search and category query filtering are not implemented; the Android app must not represent these as server-side filters. There is no need for an API/DTO change: the current Android routes and DTOs match the observed contract.
- Device `2404ARN45A` (Android 16/API 36) accepted a direct debug APK install once through ADB. The app rendered the synthetic categories/product and product details; Django logged HTTP 200 for categories, listing, and product detail. The APK at that point used the default physical-device-reachable base URL `http://10.0.2.2:8000/api/v1/`. The instrumented run later failed installing the separate test APK with `INSTALL_FAILED_USER_RESTRICTED`, so zero instrumentation tests ran. Read-only device diagnostics reported `no_install_apps` and `no_install_unknown_sources`; no installer/security settings were changed. The app does not call the health endpoint during catalogue startup, so device-side health verification is not claimed; health returned 200 in the live host-side check. Android-side offline/error recovery was not validated on-device.
- Backend checks: normal Django system checks passed; migrations applied and `makemigrations --check --dry-run` found no changes; all 58 backend tests passed, including the 8 catalogue tests. `check --deploy` reports existing OpenAPI/schema warnings unrelated to catalogue APIs.
- GitHub tracking: [Issue #22 — Task 015: Restore PostgreSQL and verify Android catalogue integration](https://github.com/talhawaseer/delivery/issues/22).
