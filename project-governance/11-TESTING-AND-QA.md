# 11 — Testing and QA

## Test layers
- Unit tests for pricing, approved future promotions, status transitions and validation.
- API tests for authentication, permissions, filtering and business rules.
- Database tests for transactions, stock contention and constraints.
- Frontend tests for checkout/admin critical paths.
- End-to-end tests for complete customer-to-admin workflow.
- Manual responsive and accessibility checks.

## Mandatory automated test scenarios
1. Anonymous customer can browse catalogue.
2. Guest checkout requires valid contact and delivery information.
3. Registered customer can manage own saved addresses.
4. Customer cannot view another customer's order.
5. Inactive/out-of-stock product cannot be ordered.
6. Server ignores client-supplied total and recalculates amount.
7. Whole-order minimum is enforced.
8. Delivery fee uses configured zone/category rules.
9. Mixed-category delivery calculation follows the explicitly approved formula.
10. Duplicate checkout does not create duplicate orders.
11. Stock cannot become negative under concurrent order attempts.
12. Invalid order status transition is rejected.
13. Customer cannot verify payment or assign a rider.
14. Receipt upload validates size/type and remains unverified until staff review.
15. Staff verification records actor and timestamp.
16. Rider assignment is staff-only.
17. Secrets and debug traces are not exposed in production settings.

## Definition of test completion
- Tests run from a documented command.
- New business logic has positive and negative tests.
- Existing tests remain passing.
- Test data is synthetic.
- Known limitations are recorded in the GitHub Issue and release notes.
