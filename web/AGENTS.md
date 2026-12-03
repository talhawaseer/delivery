# Web Agent Instructions

Applies to `web/`.

- Stack: React + TypeScript + Vite.
- One web application with customer storefront and protected admin route groups.
- Use a centralized API client and typed request/response contracts.
- Use the generated OpenAPI contract as the source for API types where practical.
- Keep feature code grouped by domain: auth, catalog, cart, checkout, orders, admin.
- Do not duplicate pricing, discount, stock, delivery fee or authorization logic in the browser.
- Never put secrets or privileged tokens in frontend environment variables/bundles.
- Treat all client-side route guards as UX only; backend enforces permissions.
- Handle loading, empty, validation, success and failure states.
- Use accessible forms, labels, keyboard navigation and responsive layouts.
- Customer pages must not expose admin data; admin pages must require authenticated staff access.
- Test checkout, order status display, receipt upload and admin critical actions.
- Do not implement Android/rider portal/supplier portal/Phase 2 features in this web app unless the owner changes scope.
