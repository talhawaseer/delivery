# 01 — Product Requirements

## 1. Scope
### In scope
- Public/customer-facing responsive website.
- Admin website with protected staff access.
- Product catalogue for groceries and food.
- Categories, product details, availability and centrally managed prices.
- Cart and scheduled checkout.
- Customer account optional; email/password accounts supported.
- Multiple saved customer addresses for registered customers.
- COD and bank transfer.
- Customer bank-transfer receipt upload.
- Admin payment verification.
- Admin order management and manual rider assignment.
- Category- and delivery-zone-based delivery charge.
- Whole-order minimum order value.
- Promotions/coupons are excluded from initial checkout. A later task may add them after explicit owner approval and documented rules.
- Order status history and customer order status view.

### Out of scope for Phase 1
- Native Android applications.
- Dedicated rider app or rider portal.
- Live GPS tracking or route optimization.
- Supplier portal or supplier login.
- Multi-vendor marketplace and supplier self-service.
- Prescription or OTC medicine sales.
- General merchandise catalogue.
- Automated dispatch.
- Online payment gateway integration.
- Automated refunds or bank integrations.
- Multi-city operations.
- iOS.

## 2. Customer capabilities
- Browse active products and categories without being forced to register.
- Add individual products to a cart.
- Select a delivery address and scheduled date/time slot at checkout.
- Provide contact details for guest checkout.
- Choose an available payment method: COD or bank transfer.
- Upload bank-transfer receipt when bank transfer is selected.
- Receive an order reference and see current order status.
- Registered customers can manage multiple saved addresses and view order history.

## 3. Admin capabilities
- Secure admin/staff sign-in.
- Create, edit, deactivate and categorize products.
- Maintain price and stock/availability information.
- Configure delivery zones, category fees and minimum order value.
- View and search orders.
- Confirm or reject orders.
- Move orders through allowed statuses.
- Assign a company rider by recording rider name/contact details against an order.
- Review bank-transfer receipt and mark payment verified or rejected.
- View basic sales, order, inventory and delivery reports (report definitions TBD).

## 4. Business rules requiring final values
The following values must be configured by the project owner before operational testing:
- City and delivery zones.
- Category list and category-to-delivery-fee mapping.
- Delivery zone definitions and fees.
- Minimum order value and whether it differs by zone (currently whole-order minimum).
- Available delivery dates, time slots, capacity and cut-off rules.
- Tax treatment and whether displayed prices include tax.
- Stock reservation and stock decrement timing.
- Cancellation cut-off and refund policy.
- Promotion eligibility, discount, expiry, cap and stacking rules are required only before a future owner-approved promotion implementation; promotions are excluded from initial checkout.
- Customer support contact details.
- Order retention and receipt retention periods.

## 5. Non-functional requirements
- Responsive web UI for common mobile and desktop screen sizes.
- Server-side validation for all business-critical inputs.
- Role-based authorization on every protected API operation.
- Passwords hashed using Django's supported secure password hashing.
- Secrets and uploaded files not stored in source control.
- Database migrations committed and reproducible.
- Automated tests for pricing, order creation, permissions and order transitions.
- Error messages must not expose stack traces, secrets or internal database details.
- Use HTTPS in any hosted environment.
