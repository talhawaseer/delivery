# ADR-0001: Monorepo for capstone

- Status: Accepted
- Date: 2026-11-10
- Owner: Project owner

## Context
The project has a React web client, Django API and future Android client, developed by a two-person team with one primary AI agent.

## Decision
Keep the applications and governance documents in one Git repository while preserving independent application boundaries.

## Alternatives considered
Separate repositories would create additional coordination and API versioning overhead for this small team.

## Consequences
Shared issues and documentation are easier to manage. Module-specific instructions are required to avoid cross-project confusion.

## Implementation / migration
Keep `web/`, `backend/`, `android/` and `project-governance/` as separate top-level directories. Use Django REST API as the integration boundary.
