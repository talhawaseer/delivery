# 09 — UI/UX Standards

## General
- Responsive, accessible, mobile-first customer experience.
- Clear distinction between customer storefront and staff admin area.
- Consistent typography, spacing, color tokens, buttons, forms and feedback.
- Use semantic HTML and accessible labels/focus states.
- Every async view must handle loading, empty, success and error states.
- Confirm destructive actions.
- Show prices in PKR with consistent formatting.

## Customer storefront
- Category navigation: groceries and food.
- Product cards show image, name, price and availability.
- Cart clearly shows quantities, subtotal, delivery charge, discount and total.
- Checkout clearly explains scheduled delivery slot and payment choice.
- Do not promise a delivery slot until server confirms availability.
- Order status page must identify current status and next expected step where known.

## Admin
- Separate navigation for dashboard, products, categories, inventory, orders, payments, delivery setup and promotions.
- Tables support useful search/filtering and clear empty states.
- Status changes and payment verification require explicit confirmation and show the result.
- Show audit-relevant actor/time information where appropriate.
- Avoid exposing customer personal data to staff without an operational need.

## Design system
- Establish tokens and reusable components before building many screens.
- Do not add multiple UI libraries for the same purpose.
- Prefer shared form, table, modal, badge, alert and loading components.
- UI is not a security boundary; API authorization remains mandatory.
