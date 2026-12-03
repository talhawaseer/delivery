# 04 — Business Rules

## Catalogue
- Products are centrally managed by authorized staff.
- Only active and available products are orderable.
- Store price and availability on the server.
- Product category in Phase 1 must be groceries or food.
- Product images must be validated for file type and size; storage location is configurable.

## Cart and pricing
- Client-submitted product IDs and quantities are requests, not trusted totals.
- Backend reloads current product prices and availability at checkout.
- Backend calculates subtotal, delivery fee and grand total. Initial checkout applies no promotion or promotion discount; any future discount rules require explicit owner approval.
- Delivery fees are fixed per zone: Zone 1 food PKR 100 and groceries PKR 100; Zone 2 food PKR 150 and groceries PKR 150; Zone 3 food PKR 200 and groceries PKR 200. For mixed-category orders, add both applicable category fees together. Do not calculate fees by distance. The required Other zone and its category fees are managed in application settings.
- Minimum order applies to the whole order and is evaluated before discounts. The amount is managed in application settings; a blank value disables the minimum check.
- Tax is managed in application settings and may be enabled or disabled. A rate is required when enabled.
- Server rejects invalid quantities, inactive products and insufficient stock.
- Price changes between cart and checkout must be shown to customer before final submission.
- Checkout requirements are managed by authorized staff in application settings. A blank minimum amount disables that check; tax can be enabled with a configured percentage; Other-zone fees, fixed delivery days/slots and cancellation/refund policy fields are configurable. Guest email is optional and not required in this version; collection/requirement is deferred to the next version.

## Order creation
- Create order and order items in a database transaction.
- Persist immutable order-item snapshots: product name/SKU, unit price, quantity and relevant category at purchase time.
- Persist address/contact snapshots so later profile edits do not rewrite old orders.
- Generate a non-sequential public order reference.
- Prevent accidental duplicate submissions using an idempotency strategy or equivalent duplicate-submit protection.
- Guest checkout is allowed without account creation. Collect full name, phone, delivery address and delivery area/zone. Guest email is optional and not required in this version.
- Guests access order status using the unique public order reference and the phone number supplied for the order. The lookup endpoint must verify both, avoid putting the phone in a URL, and be rate limited.
- Do not reserve or deduct stock when a customer places an order. Reserve/deduct at authorized admin order confirmation. Revalidate availability at confirmation and protect the stock update transactionally. Stock restoration for cancellation, rejection and failed delivery is explicitly deferred from this version.

## Supplier fulfilment
- Supplier sourcing and coordination are internal/manual in Phase 1.
- Supplier is not a system user and does not directly update order data.
- An order may contain items sourced from multiple suppliers; the company coordinates the consolidated customer delivery.
- Partial fulfilment/substitution behavior: contact customer and offer replacement or cancellation. Record the customer's decision. Exact refund/accounting behavior is TBD.

## Delivery
- Admin records assigned company rider name and contact details.
- No rider account, app, live GPS or automatic dispatch in Phase 1.
- Delivery charges are fixed by category and zone: Zone 1 food/grocery PKR 100 each; Zone 2 food/grocery PKR 150 each; Zone 3 food/grocery PKR 200 each. Mixed grocery/food orders add both applicable fees. Distance-based fees are not used. An Other zone is supported through application settings; staff must configure its fixed food and grocery fees before it can be used.
- Delivery slots are manually configured fixed slots with no automatic capacity limits in the initial phase. Staff configure delivery days and slot times in application settings; unconfigured dates and slots are not exposed.

## Payment
- COD is payable on delivery; payment collection confirmation is a staff operational action.
- Bank transfer requires customer receipt upload and manual admin verification.
- Receipt upload does not mean payment is verified.
- Only authorized staff can set payment verification state.
- Record verifier, timestamp and outcome.
- No direct bank API or payment gateway in Phase 1.

## Promotions
- Promotions are excluded from initial checkout by owner decision. Do not apply promotions, calculate promotion discounts or show a coupon-code field in the initial checkout UI.
- A later task may add promotions only after explicit owner approval and documented eligibility, discount, expiry, cap, usage-limit and stacking rules.
- Never trust a client-supplied discount value or coupon outcome.

## Cancellation and refunds
- Cancellations and refunds are admin-managed in Phase 1; automated refund processing is excluded.
- Cancellation eligibility, reason requirements, refund approval/method and refund audit requirements are configurable in application settings. Automated refund processing remains excluded.
- Do not mark an order refunded merely because it was cancelled.
- Keep payment and order status as separate concepts.

## Order status
Initial sequence:
`Placed → Confirmed → Preparing → Ready for Dispatch → Out for Delivery → Delivered`

Exception states:
`Rejected`, `Cancelled`, `Delivery Failed`.

- Backend enforces permitted transitions.
- Every transition records actor, timestamp and optional reason.
- Customers cannot directly set status.
- Reopening or reversing a status requires an authorized staff action and audit entry.
