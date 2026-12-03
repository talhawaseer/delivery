# 12 — Deployment and Operations

## Phase 1 demo deployment
- Deploy backend and web frontend to a controlled demo environment.
- Use environment-specific configuration.
- Enable HTTPS.
- Set `DEBUG=False` in hosted environments.
- Restrict `ALLOWED_HOSTS`, CORS and database network access.
- Run migrations as a deliberate release step.
- Collect static assets and configure media/file storage.
- Create a non-default admin account; do not expose Django admin unnecessarily.
- Use synthetic/demo customer data.

## Operational essentials
- Application and web server logs without passwords, tokens, receipt contents or unnecessary personal data.
- Health endpoint that reveals no secrets.
- Database backup schedule and a tested restore procedure before pilot.
- Dependency update process.
- Documented rollback process.
- Monitor disk usage, database capacity and failed requests.

## Budget
Initial budget stated: USD 100. Before choosing hosting, calculate:
- VPS cost and renewal.
- Domain and DNS.
- File storage and backups.
- Email/SMS or notification charges.
- Payment/bank-related charges.
- Any paid AI or developer tools.

Do not purchase paid services or create recurring commitments without project owner approval.

## Production readiness
Phase 1 academic demonstration does not imply production readiness. Phase 2 pilot requires a separate launch checklist, privacy/terms review, support process, incident contact, backup/restore evidence and security review.
