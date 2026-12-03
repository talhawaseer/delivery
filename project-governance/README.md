# Home Delivery Project — Governance Documentation Pack

This pack is the Markdown source of truth for the Phase 1 web MVP and the AI-assisted development process.

## How to use
1. Extract `project-governance/` into the root of the existing `home-delivery-platform` repository.
2. Keep the root `AGENTS.md` at repository root. Keep the specialist files in their matching directories.
3. Create GitHub Issues for implementation tasks. Each issue must identify scope, acceptance criteria, dependencies and test expectations.
4. Ask the primary AI agent to read the root `AGENTS.md` and relevant specialist instructions before changing code.
5. Update these documents through GitHub pull requests when an approved business decision changes.

## Current project baseline
- Phase 1: customer website + admin website; groceries and food only.
- Phase 2: Android customer/rider/admin capabilities and real-customer pilot, subject to later planning.
- Backend: Python, Django, Django REST Framework.
- Web: React + TypeScript.
- Database: PostgreSQL.
- Hosting target: cloud VPS.
- Currency: PKR. Initial UI language: English.
- Team: two people. Human project owner supervises one primary AI coding agent.
- Task tracking: GitHub Issues.
- AI autonomy: full technical autonomy within this document's safety, audit and environment boundaries. Business/product decisions remain human-owned.

## Important limitation
This is a specification and governance baseline, not proof of regulatory compliance, security certification or production readiness. Requirements marked `TBD` must be resolved before the affected feature is implemented or launched.
