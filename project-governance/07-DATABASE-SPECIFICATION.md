# 07 — Database Specification

This is a conceptual baseline. Final fields, indexes and constraints are refined in migrations and reviewed against business rules.

## Core entities
### PlatformSettings
- Singleton staff-managed configuration for minimum order amount, tax enabled/rate and guest email requirement.
- Approved mixed-category fee behavior remains fixed to sum applicable category fees.
- Inventory reservation/deduction lifecycle is not configured or implemented by this settings foundation.

### User
- Django user identity.
- Email as login identifier if configured; email uniqueness and verification policy TBD.
- Password handled only by Django's authentication system.
- Staff status and groups/permissions managed server-side.

### CustomerProfile
- One-to-one relation to user for registered customers.
- Name and contact phone.
- Optional profile metadata.

### Address
- Customer owner (nullable only if a deliberate guest-order snapshot model is used).
- Recipient name, phone, address lines, area/zone, delivery notes.
- Active/default flags for saved addresses.

### Category
- Name, slug, active flag, category type.
- Phase 1 allowed category types: grocery and food.

### Product
- Category, name, description, SKU, current price, active flag, image reference.
- Stock tracking policy and availability.
- Price must be non-negative; quantity and stock cannot be negative.

### InventoryMovement
- Product, quantity delta, movement type, reason, actor and timestamp.
- Supports audit of manual stock changes and order-related stock movement.

### DeliveryZone
- Name, boundaries/area definition, active flag.
- Exact geographic representation TBD; do not assume live maps are needed.

### DeliveryFeeRule
- Zone, category, fee, active/effective dates.
- Fees are fixed per zone/category: Zone 1 food and grocery PKR 100 each; Zone 2 food and grocery PKR 150 each; Zone 3 food and grocery PKR 200 each. Mixed-category orders sum the applicable category fees. No distance-based calculation. Additional zones require owner-approved fee values before configuration.

### DeliverySlot
- Manually configured date, start/end time and active status; initial Phase 1 has no automatic capacity limits.
- Delivery days and slot times are fixed records managed by staff in application settings; no slots are seeded by default.

### Order
- Public reference, customer (nullable for approved guest checkout), customer contact snapshot, delivery address snapshot, zone, scheduled slot.
- Status, subtotal, discount, delivery fee, tax and total, currency (PKR). Tax enablement and rate are managed in PlatformSettings.
- Payment method and separate payment state.
- Created/updated timestamps.

### OrderItem
- Order, optional product relation, product name/SKU/category snapshot, unit price snapshot, quantity, line total.
- Snapshot fields preserve historical purchase record.

### OrderStatusHistory
- Order, old status, new status, actor, reason, timestamp.

### Payment
- Order, method, amount, state, receipt file reference, verifier, verification timestamp and rejection reason.
- Payment state is independent of order status.

### RiderAssignment
- Order, rider name, rider phone, assigned by, assigned timestamp, delivery notes.
- Phase 1 does not require a rider user account.

### Promotion
- Name, type, eligibility, start/end, active flag, limits and discount parameters.
- Deferred from initial checkout. Model and rules require a later owner-approved promotions task.

## Required integrity rules
- Use foreign keys and appropriate deletion behavior.
- Never cascade-delete historical orders or payment records as a side effect of deleting a product/customer.
- Enforce non-negative monetary values and quantities.
- Use decimal types for currency, never floating point.
- Use transactions and row locking where needed for stock and slot capacity.
- Index order reference, order status, created timestamp, product category/active and relevant foreign keys.
- Store timestamps consistently (UTC in database/application; display in configured local timezone).
- Keep order and payment audit history.
