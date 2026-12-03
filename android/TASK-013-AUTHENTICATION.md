# Customer authentication — implementation and validation

Issue: [#16 — Define customer authentication contract for Android](https://github.com/talhawaseer/delivery/issues/16)

## Audit findings and contract

The existing identity model is Django's custom `accounts.User` derived from `AbstractUser`.
It uses Django's default password hasher and configured password validators. Before this work,
DRF used `SessionAuthentication`; `SessionMiddleware` and `CsrfViewMiddleware` were enabled, but
there were no customer API registration, login, logout, session-status or CSRF bootstrap routes.
Production settings already required HTTPS and enabled `Secure` session/CSRF cookies; shared
settings set session cookies HttpOnly and SameSite=Lax.

The implemented API under `/api/v1/` is:

| Method and path | Request | Success |
|---|---|---|
| `GET /auth/csrf/` | None | `{"csrf_ready":true}` and CSRF cookie |
| `POST /auth/register/` | `{email,password}` | 201 `{id,email}`; creates a regular active customer but does not sign them in |
| `POST /auth/login/` | `{email,password}` | 200 `{id,email}` and Django session cookie |
| `GET /auth/session/` | Django session cookie | `{authenticated,user}`; user is null when signed out/expired |
| `POST /auth/logout/` | Authenticated session plus CSRF | `{logged_out:true}` and server session invalidation |

Registration and login require `X-CSRFToken` and same-origin `Origin` headers, enforced explicitly
on their public DRF views. Logout uses DRF `SessionAuthentication`, which enforces CSRF for the
authenticated unsafe request. Login rotates the Django CSRF token and session key. Invalid login
returns a generic 401 `invalid_credentials`; validation and throttle errors use the shared
`{"error":{"code","detail"}}` envelope. Login is limited to 5 attempts/minute and registration
to 3/hour using scoped DRF throttles.

Registration accepts only email and password. The server generates an internal username and
explicitly sets `is_staff=False` and `is_superuser=False`; extra client role fields are ignored.
Emails are normalized and unique case-insensitively. The additive migration adds a conditional
unique constraint for non-empty emails. The configured local development DB was checked and had
zero duplicate non-empty email groups before migration; migration `0003` is applied locally.
Rollback is `python manage.py migrate accounts 0002`; it removes only the constraint. Production
must run the same duplicate-email preflight before deploying this migration.

## Android behavior and security

The catalogue exposes an Account/Sign in entry. Login and registration use the existing Retrofit
client. The OkHttp cookie jar keeps only `sessionid` and `csrftoken`, persists them as AES-GCM
ciphertext under a non-exportable Android Keystore key, and restores them after process restart.
The app sends the CSRF token and same-origin `Origin` on unsafe requests. It checks session state
at startup and on app resume; confirmed expiry clears stored cookies. Logout clears local cookies
only after the backend confirms logout. A failed logout leaves the UI signed in. Passwords remain
transient in the input/request path and are never placed in saved state or logs. BASIC development
logging omits bodies, and `Authorization`, `Cookie`, `Set-Cookie`, and `X-CSRFToken` are redacted.
The Android manifest disables backup. No dependency was added for cookie encryption.

Guest browsing, cart, checkout and guest order lookup remain available without signing in. Customer
login does not grant staff access, and customer registration cannot create staff/superuser users.
New registrations are active immediately; email verification and password recovery are not
implemented. Saved-address/account profile workflows remain outside this task.

The default Django cache is process-local. DRF throttles provide local abuse limiting, but a
multi-worker production deployment must configure a shared cache for consistent cross-worker rate
limits. This implementation does not claim to be a production security certification.

## Validation

- `backend/.venv/Scripts/python.exe manage.py test --verbosity 1`: **72 tests passed**. Includes registration/hash/role protection, case-insensitive duplicate, password validation, valid/invalid CSRF, login/session cookie, session-key rotation, secure cookie flags, session restoration/expiry, logout, private cart isolation and registration/login throttling.
- Django checks: `manage.py check`, `manage.py check --database default`, and `manage.py makemigrations --check --dry-run` passed; no pending migrations.
- `ruff check` on all changed Python source/migration files passed.
- `manage.py spectacular --file <temporary-path>` generated OpenAPI with all five auth paths and declared `Origin`/`X-CSRFToken` headers. It still emits pre-existing warnings for unrelated order, delivery and receipt APIViews whose schemas are incomplete.
- Android `testDebugUnitTest`: **60 passed, 0 failed, 0 skipped**.
- Android `compileDebugAndroidTestKotlin`, `assembleDebug`, `assembleDebugAndroidTest`, and `lint`: passed. Instrumentation compilation is not test execution.
- Android controlled HTTP tests cover CSRF/header behavior, session-cookie retention across repository recreation and logout cleanup. Instrumentation tests for Android Keystore persistence and the account form compiled but could not execute.
- A live HTTP smoke test against the running local Django/PostgreSQL service with a temporary synthetic account passed CSRF bootstrap, registration, login, authenticated session retrieval, logout and post-logout session invalidation. The synthetic account was deleted and cleanup confirmed zero leftovers.
- Physical Android-to-Django integration was **not verified**: `adb devices -l` listed no device and no Android emulator executable was available. `connectedDebugAndroidTest` executed zero tests and failed with `DeviceException: No connected devices!`. The live HTTP smoke test is backend integration, not Android device integration.

## Known limitations

- No email verification, password reset, customer profile or saved-address API is introduced.
- DRF throttle consistency across production workers depends on configuring a shared cache.
- The Android account/Keystore instrumentation tests still require execution on a connected approved Android device or emulator.
