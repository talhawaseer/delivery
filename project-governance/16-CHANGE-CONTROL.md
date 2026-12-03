# 16 — Change Control

## Business change
A change to business model, product scope, categories, pricing, delivery policy, payments, refund rules, customer commitments or launch phase requires an explicit project-owner decision.

Process:
1. Create a GitHub Issue labelled `business-decision`.
2. State current rule, proposed change, reason and impact.
3. Identify affected requirements, data, API, UI, tests, cost and schedule.
4. Wait for owner decision.
5. Update this pack and implementation issues.
6. Implement only after the decision is recorded.

## Technical change
The AI agent may make technical changes autonomously if they preserve approved business behavior and meet security/data-integrity requirements. Record architecture-impacting changes in an ADR under `decisions/`.

## Architecture Decision Records
Use `decisions/ADR-TEMPLATE.md`. Record context, decision, alternatives, consequences and migration plan.

## Documentation precedence
- This pack defines the current approved baseline.
- Newer owner-approved decisions supersede older statements.
- A GitHub Issue or chat message is not a durable specification change until summarized in the repository documentation.
