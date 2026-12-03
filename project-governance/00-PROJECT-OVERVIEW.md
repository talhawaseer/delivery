# 00 — Project Overview

## Product summary
A managed local delivery service operating initially in one city. The company centrally manages the customer-facing catalogue, pricing, inventory records, order intake and fulfilment coordination. Suppliers are sourced and coordinated internally; suppliers do not receive accounts or direct system access in Phase 1.

## Phase 1 objective
Deliver an academic-demonstration MVP consisting of:
- Customer website for browsing products, managing a cart, placing scheduled orders and viewing order status.
- Admin website for catalogue, inventory, customer orders, payment receipt review and manual rider assignment/status management.
- Django REST API and PostgreSQL database shared by both websites.

## Phase 1 category boundary
Included: groceries and food.
Excluded: medicines, healthcare products and general merchandise. OTC medicines are not in the Phase 1 catalogue; their inclusion requires a separate business, regulatory and operational review.

## Phase 2 direction
Potential real-customer pilot and native Android capabilities. The Android scope, rollout controls, rider workflows, support model and production-readiness criteria must be specified before Phase 2 starts.

## Stakeholders
- Project owner / product decision-maker: user.
- Delivery team: two people.
- AI development: one primary AI coding agent using ChatGPT.
- External suppliers and company riders: operational participants, not application users in Phase 1 unless later approved.

## Success criteria for Phase 1
- Demonstrate end-to-end customer order placement.
- Demonstrate admin confirmation, preparation, dispatch assignment and status updates.
- Demonstrate COD and manual bank-transfer receipt verification.
- Demonstrate server-side pricing, stock checks and role-based access.
- Pass documented acceptance tests using seeded/demo data.
- Deploy a demo environment or provide a repeatable local demonstration.

## Constraints
Target schedule: 2–3 weeks, approximately four development hours per day. This is a constrained academic MVP target, not a commitment to production-grade commercial readiness. Initial budget stated: USD 100. Hosting, domain, email/SMS, payment/banking charges and other recurring costs must be checked against this limit before purchase.
