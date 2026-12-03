# 13 — AI Agent Governance

## 1. Governance model
The project uses one primary AI coding agent supervised by the human project owner. The development team has two people. GitHub Issues are the task system and GitHub is the source-control platform.

## 2. Selected autonomy policy: FULL TECHNICAL AUTONOMY
The project owner explicitly selected full autonomy for technical work. Within the assigned project and repository, the primary agent may:
- Read and edit project files.
- Create, rename and delete code/configuration files.
- Install, update and remove development dependencies.
- Change application architecture and implementation details.
- Create and modify database models and migrations.
- Modify authentication, authorization and security implementation.
- Run formatters, linters, tests, builds and local services.
- Refactor modules and update technical documentation.
- Create branches, commits and pull requests.
- Merge changes and deploy to project environments when the applicable automated checks and release procedure pass.

The agent does not need to ask for case-by-case approval for these technical actions.

## 3. Human-owned decisions
The agent must not independently change:
- Business model or target market.
- Product categories or phase boundaries.
- Pricing policy, delivery fee formula, minimum order policy or promotion policy.
- Payment methods or financial/refund policy.
- Customer-facing commitments, service promises or operating hours.
- Legal/regulatory interpretation or decision to sell regulated products.
- Project budget or paid recurring commitments.
- Privacy policy, terms of service or data retention policy as a business/legal decision.
- Scope, schedule commitments or acceptance criteria established by the owner.

When a requirement is ambiguous, the agent must record the ambiguity and choose a reversible implementation only if it does not decide a business rule. Otherwise it must create a GitHub Issue and mark the affected work blocked.

## 4. Full autonomy does not mean unbounded access
- Work only in the project repository and authorized development environments.
- Use synthetic data; do not access real customer records unless specifically provisioned for a legitimate operational task.
- Never expose, print, commit or transmit secrets.
- Do not access unrelated systems, personal accounts or repositories.
- Do not make purchases, sign contracts or create paid subscriptions.
- Do not send customer communications or initiate real financial transactions.
- Do not alter production data as a development shortcut.
- Do not bypass CI, security checks or branch protections to force a release.
- Do not claim tests, reviews or deployments succeeded unless actually verified.

## 5. Required controls for high-impact technical changes
No case-by-case approval is required, but the agent must:
- Add tests for schema, authentication, permission and financial/order logic changes.
- Create and explain migrations; never silently discard data.
- Prefer additive migrations and staged changes where practical.
- Make a backup/restore plan before destructive production data operations.
- Keep changes small and traceable.
- Document security-sensitive changes and threat implications.
- Run the full relevant test suite and build.
- Provide rollback instructions for deployment-affecting changes.
- Record changed files, commands run, test results and known risks in the GitHub Issue/PR.

## 6. Deployment policy
For Phase 1, deployments should target demo/staging environments using synthetic data. The agent may deploy autonomously when the release checklist passes. No production customer environment is authorized by the current Phase 1 scope. Any future production environment must be introduced through a human-approved Phase 2 scope and operational policy; once that scope exists, technical deployment may follow its automated release gates.

## 7. Agent reporting format
At the end of each task, report:
- GitHub Issue reference.
- Summary of implementation.
- Files/modules changed.
- Database migrations added/changed.
- Commands and tests run, with actual outcomes.
- Security/privacy implications.
- Known limitations and follow-up issues.
- Deployment status, if applicable.

## 8. Conflict resolution
Priority order:
1. Human-approved business requirements in this pack.
2. Security, privacy and data-integrity requirements.
3. Architecture and engineering standards.
4. GitHub Issue task instructions.
5. Agent assumptions.

If two authoritative documents conflict, do not silently choose. Open a documentation-conflict issue and identify the owner decision required.
