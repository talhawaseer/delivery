# 10 — Security Policy

## Authentication
- Use Django's supported password hashing and authentication mechanisms.
- Never store plaintext passwords or log credentials.
- Enforce secure session/token handling appropriate to the chosen web auth design.
- Set secure, HttpOnly and SameSite cookie attributes if cookie sessions are used.
- Apply CSRF protection for cookie-authenticated unsafe requests.
- Rate-limit login, password reset, guest order lookup and uploads.

## Authorization
- Default deny.
- Enforce role/object permissions server-side on every protected endpoint.
- Customer access is limited to their own records.
- Payment verification, inventory changes, order status and rider assignment are staff-only operations.
- Do not trust frontend route guards as authorization.

## Data protection
- Keep secrets in environment variables or a secret manager, never in Git.
- Use HTTPS in hosted environments.
- Restrict database network access.
- Validate and constrain file uploads; store outside executable/public paths where possible.
- Avoid collecting unnecessary personal information.
- Do not put sensitive customer data in analytics or routine logs.
- Define retention/deletion rules before real customer launch.

## Financial and order integrity
- Server calculates all prices, discounts, delivery fees and totals.
- Payment state is separate from order status.
- Receipt upload is not proof of payment; authorized staff verifies.
- Use transactions for order creation, stock changes and slot capacity.
- Record audit history for sensitive staff actions.

## AI-agent security
- Agents may edit security code under the selected full-autonomy policy, but must add/maintain tests and document security-sensitive changes.
- Agents must never copy real secrets, customer records or payment receipts into prompts, test fixtures, logs or commits.
- Use synthetic data in development.
- Do not disable authentication, permissions, CSRF, TLS or validation merely to make a test pass.
- A security regression must be fixed, not waived silently.

## Launch caveat
This document is not a security audit. Before real-customer launch, conduct dependency review, configuration review, access-control tests, backup/restore test and an independent security review appropriate to the risk.
