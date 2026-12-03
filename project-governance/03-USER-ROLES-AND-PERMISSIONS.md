# 03 — User Roles and Permissions

## Phase 1 roles
### Anonymous visitor
- Browse active catalogue.
- Build a temporary cart.
- Place guest order only if checkout collects required contact and delivery details.
- View an order only through a secure, unguessable access mechanism or authenticated account. Exact guest order lookup design is TBD.
- Must not access admin data or another customer's order.

### Registered customer
- All anonymous capabilities.
- Manage own profile and saved addresses.
- View only own orders.
- Upload payment receipt for own eligible order.
- Must not change server-calculated prices, payment verification state, order status or staff assignments.

### Administrator / staff
- Access admin functions according to assigned permissions.
- Manage products, categories, inventory, zones, fees, promotions and orders.
- Verify bank-transfer receipts.
- Assign rider details and update operational status.
- View reports allowed by their role.

### Superuser
- Django superuser capability for trusted technical administration only.
- Use sparingly; do not use a superuser account for routine staff operations.

## Permission model
Use Django authentication and explicit permissions/groups. Do not rely on hiding UI controls. Every API endpoint must enforce authorization server-side.

Suggested staff permissions:
- `catalog.view_product`, `catalog.change_product`, `catalog.add_product`
- `inventory.view_stock`, `inventory.change_stock`
- `orders.view_order`, `orders.change_order`, `orders.verify_payment`
- `deliveries.assign_rider`, `deliveries.change_delivery_status`
- `promotions.manage_promotion`
- `reports.view_reports`

## Authorization invariants
- Customers may access only their own profile, addresses, receipts and orders.
- Anonymous order lookup must use a high-entropy token, rate limiting and minimal data exposure if implemented.
- Staff actions must be attributable to an authenticated staff identity.
- Never accept `is_staff`, role, payment_verified, price, discount amount or final order total from a customer client as authoritative.
- Default-deny permissions for new endpoints.
