# Android app foundation

Native Android application using Kotlin, Jetpack Compose and Gradle.

Suggested packages:
- `core/` — networking, storage, common UI and utilities
- `feature/` — feature-oriented screens and state
- `data/` — repositories and DTO mappings
- `domain/` — use cases and domain models (keep this lightweight)

This task establishes the Kotlin/Compose/Material 3 foundation, centralized navigation,
manual configuration and placeholder Home/About destinations. Business features are
intentionally deferred to later Android tasks.

Task 002 adds a centralized Retrofit/OkHttp/Kotlin Serialization client for the confirmed
`GET /api/v1/health/` endpoint. See [API_COMPATIBILITY.md](API_COMPATIBILITY.md) for the
backend audit and local networking notes.

Build and test from this directory:

```text
gradlew.bat assembleDebug
gradlew.bat test
gradlew.bat lint
```

The debug API base URL is `http://10.0.2.2:8000/api/v1/` for an Android emulator.
It is generated through `BuildConfig` and can be changed without editing feature code:
`gradlew.bat assembleDebug -PapiBaseUrl=http://127.0.0.1:8000/api/v1/`. For a physical
device, first run `adb reverse tcp:8000 tcp:8000`. Release builds default to the deployed
HTTPS API at `https://delivery.vexel.pk/api/v1/`; override it with
`-PreleaseApiBaseUrl=https://.../api/v1/` when building another environment.

The development manifest permits cleartext traffic only for debug builds. Production
must use HTTPS. The client uses 15-second connect/read/write/call timeouts, BASIC debug
logging with authorization/cookie headers redacted, and no automatic retries.

For a local internal-testing release, provide a keystore outside the repository through
`DELIVERY_RELEASE_KEYSTORE`, `DELIVERY_RELEASE_STORE_PASSWORD`,
`DELIVERY_RELEASE_KEY_ALIAS` and `DELIVERY_RELEASE_KEY_PASSWORD`. Keystores and signing
credentials must never be committed. Without these variables, release builds remain unsigned.

Live backend instrumentation test:

```text
adb reverse tcp:8000 tcp:8000
gradlew.bat connectedDebugAndroidTest -PapiBaseUrl=http://127.0.0.1:8000/api/v1/
```

The API foundation is in `core/network`. `NetworkModule` owns JSON, Retrofit, OkHttp,
timeouts, safe development logging and a future `Authorization` header provider. UI code
should call a repository, not Retrofit directly. `DeliveryApi` intentionally contains only
the verified health and catalogue endpoints. Catalogue DTOs, repository, `StateFlow`
ViewModel and Compose UI live under `features/catalogue`. Categories are rendered as reusable
filter chips; products are loaded page-by-page and category-filtered locally for the loaded
results. The backend now supports `search` and `category` for a future server-side search UI.
Stock/availability is not
shown because the public serializer does not expose it.

Product details use the verified `GET /products/{id}/` route and the existing product DTO.
Catalogue cards navigate using the integer product ID. The detail screen handles 404, network,
loading, retry and missing-image states. The Android search UI remains out of this task; when
added, it should use the server-side contract documented in API_COMPATIBILITY.md.

## Local cart

The cart is a local draft shared across catalogue and product-detail navigation. `CartViewModel`
merges entries by backend product ID, serializes quantity and display snapshots through
`SharedPreferencesCartStore`, and calculates only a local subtotal using `BigDecimal` and the
captured price string. The cart persists across normal app restarts. Invalid/corrupt snapshots
surface a recovery message instead of being silently treated as valid data. Stored prices and
quantities are not authoritative; future checkout must revalidate products, prices, stock and
totals with the backend. No backend cart endpoint or order behavior was added.

Use MVVM/UDF, coroutines and Flow in later feature tasks. Use DataStore for preferences,
and secure platform storage for auth tokens.
Do not commit `local.properties`, signing keys or secrets.

## API configuration and local development

The default debug URL is `http://10.0.2.2:8000/api/v1/`, which reaches the host machine
from the Android emulator. A physical device needs the development computer's LAN address
and firewall access, for example:

```text
gradlew.bat assembleDebug -PapiBaseUrl=http://192.168.1.20:8000/api/v1/
```

`apiBaseUrl` is a Gradle build property, not UI/business configuration. Release builds use
`-PreleaseApiBaseUrl=https://.../api/v1/` and reject non-HTTPS URLs at runtime. Cleartext is
enabled only in the debug manifest for a local Django server; production certificate
validation is not bypassed.

## Backend compatibility report

Audited on 2026-11-30 from the Django source and URL configuration:

- Base prefix: `/api/v1/`; schema endpoint: `/api/schema/`; Swagger UI: `/api/docs/`.
- Verified public connectivity endpoint: `GET /api/v1/health/` -> `{"status":"ok"}`.
- Public customer reads currently include `/categories/` and `/products/`, both paginated by
  DRF's `{count,next,previous,results}` shape. These are intentionally not added here.
- Customer authentication uses Django session cookies, not JWT. `/auth/csrf/` bootstraps the
  CSRF cookie; registration and login use `/auth/register/` and `/auth/login/`; `/auth/session/`
  restores and revalidates sessions; `/auth/logout/` invalidates the server session. Unsafe
  requests carry the CSRF cookie value in `X-CSRFToken` and a same-origin `Origin` header.
  Android stores session and CSRF cookies encrypted with an Android Keystore AES-GCM key.
- API errors are wrapped as `{"error":{"code":"...","detail":"..."}}`; validation
  details may be an object. HTTP errors use normal DRF status codes. Error parsing preserves
  backend code/detail when available.
- No rate-limit response contract or file-upload client contract was found relevant to this
  foundation. The backend health endpoint has no authentication requirement.

The Django OpenAPI schema is generated from the installed backend source. Authentication request,
response and status serializers are included in its generated paths.

Live validation on 2026-11-30: `GET http://127.0.0.1:8000/api/v1/health/` returned HTTP 200
with `{"status":"ok"}`. No Android emulator/device was online for an instrumented test (the
listed ADB device was offline), so the live result validates the backend and host networking,
not an on-device Android run.

## Customer authentication

The account entry is available from the catalogue and does not gate guest browsing, cart,
checkout or guest order lookup. Registration and login accept email/password; registration
uses the configured Django password validators and creates only a non-staff customer. New
accounts are active immediately; email verification and password recovery are not implemented
by this task.

The Android Retrofit client performs a CSRF bootstrap before registration, login and logout.
Its OkHttp cookie jar persists only `sessionid` and `csrftoken`, encrypted with AES-GCM under a
non-exportable Android Keystore key. It supplies the Django CSRF header and same-origin request
origin on unsafe methods. Login does not persist the password. Session state is revalidated at
startup and when the app resumes; a failed logout keeps the signed-in state so the UI does not
claim the server session ended. Logout clears local cookies after a successful server response.
Sensitive headers are redacted from development logging and request/response bodies are not
logged. See [API_COMPATIBILITY.md](API_COMPATIBILITY.md) for the endpoint contract and
`TASK-013-AUTHENTICATION.md` for audit, tests and validation outcomes.

## Verification

```text
gradlew.bat test
gradlew.bat assembleDebug
gradlew.bat lint
```

The unit tests use MockWebServer and synthetic responses only. A live backend check requires
the Django service and its `homedelivery` PostgreSQL database to be running and is not
substituted by these tests. For Task 003, the backend service could not be restarted because
that local database was absent; no live catalogue result is claimed. UI tests compile as
instrumented tests but require an online Android device/emulator to execute.

## Checkout UI foundation (Task 006)

The cart now opens a checkout screen that reuses the shared `CartViewModel` and displays
the existing local cart snapshot and provisional subtotal. Customer form state is held in
`CheckoutViewModel` while the checkout destination remains on the navigation back stack.

The form matches the backend checkout serializer fields that are safe to collect without
submitting an order: full name, phone, optional email, delivery address and area. Validation
is limited to non-empty required fields and basic optional-email syntax. Delivery zones, slots,
payment methods, delivery fees, stock checks, final totals and order submission remain excluded
because they require server-controlled configuration and a later task. No checkout API,
customer-detail persistence, backend migration or business rule was added.

## Payment methods (Task 008)

The backend defines exactly two checkout values: `cod` (Cash on delivery) and
`bank_transfer` (Bank transfer), enforced by `CheckoutSerializer.payment_method` and the
order model choices. Android presents those two values in checkout and preserves the choice
in `CheckoutViewModel`. COD is described as payable on delivery. Bank transfer is described
without account details because none are exposed by the backend; receipt upload and staff
verification remain outside this task. No payment API, transaction, receipt upload or payment
verification was added.

## Order creation and confirmation (Task 009)

The verified order endpoint is `POST /api/v1/orders/checkout/`. It allows guest requests
and accepts `items[{product_id, quantity}]`, `full_name`, `phone`, optional `email`, `address`,
`area`, `zone_id`, `slot_id`, `payment_method`, and an optional `idempotency_key`. The backend
re-reads active products and inventory, recalculates subtotal, configured delivery fee, tax and
grand total, validates the zone/slot/payment choice, and returns `public_reference`, status,
server totals, payment state and order-item snapshots. The response does not include zone,
address or slot fields, so the confirmation screen does not invent them.

Android generates one UUID idempotency key per checkout ViewModel. It does not automatically
retry a timeout or connection failure; such outcomes are shown as uncertain. A manual retry
reuses the same key, which matches the backend's supported idempotency behavior. The local cart
is cleared only after a successful server response. No production or real-customer order was
created during validation.

## Guest order lookup (Task 010)

Guest lookup uses the verified `POST /api/v1/orders/guest-lookup/` endpoint with only
`public_reference` and `phone` in the JSON body; the phone is never placed in a URL. The
backend compares both values against the order's stored contact snapshot and returns the
limited `OrderReadSerializer` data: reference, status, timestamps, item snapshots, server
totals, payment method and payment state. Android clears both lookup inputs after each request
and does not persist them or log them.

The backend currently has no throttling implementation on this endpoint, although governance
requires rate limiting for guest lookup. Android does not bypass this gap or add client-side
authorization; backend rate limiting and any future stronger guest token policy remain required
before production use.

## Order status and tracking (Task 011)

The customer-facing order detail route is `GET /api/v1/orders/{public_reference}/`, but it is
restricted by `CanViewOrder` to authenticated owners or authorized staff. The Android account flow
does not change the existing guest status refresh, which uses the already verified
`POST /api/v1/orders/guest-lookup/` contract with the reference and phone held only in ViewModel
memory. The response contains current status, timestamps, items, server totals and payment
state, but no status history, zone, slot or delivery-address fields. Android therefore provides
manual refresh and a documented normal/exception status timeline without fabricating history or
live tracking. The new customer session does not replace the explicitly supported guest lookup
flow. No polling, GPS or rider functionality was added.

## API failure and offline handling (Task 014)

`NetworkError` retains HTTP status, backend machine code, and parsed backend detail for typed
technical handling. `customerMessage()` maps it to fixed customer-safe copy; arbitrary backend
details and exception messages are never displayed. `safeApiCall` preserves coroutine cancellation
rather than converting it to an ordinary failure. OkHttp automatic connection retry remains disabled.

Catalogue and delivery zone/slot state retain per-resource failures so unsuccessful requests are
not shown as successful empty responses. Failed catalogue refresh clears prior catalogue data;
failed delivery refresh clears selections that cannot be confirmed. Guest order refresh retains the
last successful order and labels it as such when refreshing fails. Cart content remains local and
persists independently of network requests; storage recovery is shown instead of an empty-cart
claim when saved data cannot be read. Checkout does not allow submission while the cart is loading
or empty.

Order submission and receipt upload are never automatically retried. Order requests reuse the same
backend-supported idempotency key for an explicit manual retry; uncertain responses are called out
to the customer. Receipt upload errors with uncertain outcomes request a status refresh and are not
retried automatically. No API response cache, offline order queue, or sensitive-data persistence was
added. The backend product search contract is available; the current Android catalogue still
uses its existing loaded-page category presentation. Customer
registration/login/logout and session restoration use the newly documented Django contract.

## Delivery zones and slots (Task 007)

The backend exposes public GET endpoints at `/api/v1/admin/settings/zones/` and
`/api/v1/admin/settings/slots/` despite their admin-settings URL namespace. Zones return
`id`, `code`, `name`, `is_active` and nested fee rules; slots return `id`, `delivery_date`,
`starts_at`, `ends_at` and `is_active`. Android uses only active records and does not calculate
fees or capacity.

The backend checkout serializer accepts `zone_id` and `slot_id`, but there is no customer
address-to-zone eligibility endpoint or client-side availability reservation. The current API
therefore supports displaying and selecting active configured zones and slots only. The backend
must validate the final selection during a later order submission. The Android screen surfaces
loading, empty, error and retry states and invalidates selections that disappear on refresh.

## Task 015 local API verification (2026-12-01)

PostgreSQL 17 was running, but the configured development database `homedelivery` was absent.
The empty database was created without resetting existing databases, all repository migrations
were applied, and only synthetic grocery/food catalogue rows were inserted for this check. Django
returned health, category, product-list and product-detail responses matching
[API_COMPATIBILITY.md](API_COMPATIBILITY.md). Product search and category filtering use the
server-side `search` and `category` parameters and standard pagination.

On the physical Android 16 device, a direct ADB install of the debug APK succeeded once. The app
rendered the two synthetic categories and synthetic product; opening the product rendered server
detail data, and Django logged HTTP 200 for category, list, and detail requests. The installed APK
used `http://10.0.2.2:8000/api/v1/`; the app does not call the health route during catalogue startup,
so only the host-side health request is confirmed. A later connected test run could not install the
separate instrumentation APK (`INSTALL_FAILED_USER_RESTRICTED`) and ran zero tests. Device
diagnostics reported `no_install_apps` and `no_install_unknown_sources`; no security settings were
changed. Device-side offline recovery/error rendering was not verified. Outcomes are tracked in
GitHub Issue [#22](https://github.com/talhawaseer/delivery/issues/22).

## Task 016 instrumentation validation (2026-12-01)

The Android 16 owner user has no device-policy restrictions and the device reports no device owner.
The `no_install_apps` and `no_install_unknown_sources` strings found in `dumpsys user` are default
restrictions for other user profiles, not restrictions applied to the owner. Both the main APK and
test APK installed through normal ADB package installation during the final retry. Exact cause of
the earlier intermittent `INSTALL_FAILED_USER_RESTRICTED` could not be established; no policy or
security setting was changed.

`assembleDebug` and `assembleDebugAndroidTest` generated signed APKs at the Gradle debug output
paths. The app ID is `com.example.homedelivery`; test ID is `com.example.homedelivery.test`, targeting
the app with `AndroidJUnitRunner`. Both APKs verify with the same debug signing certificate. On
device `2404ARN45A` (Android 16/API 36), the existing 17-test suite passed, including the health
request and Compose catalogue/cart/checkout/guest-order tests. The health request returned HTTP 200.
The app displayed the synthetic live catalogue during the physical-device check; product details
were also verified against the local backend during Task 015. Inspection found no Compose assertion
for bank-transfer receipt visibility, so an 18th test was added. It compiles and packages, but the
connected rerun was blocked before installation with `INSTALL_FAILED_USER_RESTRICTED`; that new
assertion has not executed. The latest direct install attempt was also denied. No emulator SDK
package or AVD was available. See [Issue #23](https://github.com/talhawaseer/delivery/issues/23).
