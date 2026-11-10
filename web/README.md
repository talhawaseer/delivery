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
