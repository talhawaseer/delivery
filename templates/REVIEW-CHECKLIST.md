# Pull Request / Change Review Checklist

- [ ] Linked GitHub Issue and approved scope.
- [ ] No unapproved business rule changes.
- [ ] No Phase 2 feature accidentally included in Phase 1.
- [ ] Backend validates all business-critical input.
- [ ] Permissions are enforced server-side.
- [ ] Prices/totals/discounts/fees are server-calculated.
- [ ] Database constraints and migrations are safe.
- [ ] Tests cover positive, negative and permission cases.
- [ ] No secrets or real customer data committed.
- [ ] API/OpenAPI and docs updated.
- [ ] Build and relevant test suite pass.
- [ ] Rollback and known risks documented.
