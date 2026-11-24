# Web app

React + TypeScript + Vite. The customer storefront currently includes the
catalogue and responsive cart foundation.

## Development

```powershell
npm install
npm run test
npm run build
npm run dev
```

## Browser end-to-end tests

Install PostgreSQL 17 and Playwright Chromium once, then run from `web/`:

```powershell
npm ci
npm exec playwright -- install chromium
npm run test:e2e
```

The Playwright setup uses a dedicated local database named
`homedelivery_e2e` on `127.0.0.1:5433`, applies migrations, starts Django and
Vite, and seeds synthetic fixtures (customer, staff, product, stock and order).
The fixture management command is intentionally for this isolated E2E database.
The browser tests cover catalogue browsing, guest cart validation/removal,
customer denial of staff order APIs, staff login and a documented order status
transition. Checkout and order creation are not implemented, so those flows
are not covered. Tests use Chromium and a local PostgreSQL database; they do
not cover deployed browser infrastructure.

The API base URL defaults to `/api/v1`; set `VITE_API_BASE_URL` only when the
frontend and backend are served from different development origins.

## Cart behavior

- Guest carts use `localStorage` under `home-delivery.guest-cart.v1` and expire
  after 30 days. They contain product IDs, quantities and non-sensitive price
  references only.
- Authenticated carts use the backend PostgreSQL cart API and are owned by the
  authenticated session. The `CartProvider` exposes
  `mergeAfterAuthentication()` for the login/register flow to call after
  authentication succeeds.
- Guest storage is cleared only after a successful backend merge. HTTP 409
  merge conflicts remain visible so the customer can review the cart.
- Browser subtotal display is informational. The backend remains authoritative
  for prices, stock and final checkout totals.
