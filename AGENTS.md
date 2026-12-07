# GitUpskill — Agent Instructions & Engineering Standards

This monorepo enforces strict Git workflow, security, accessibility, and design-engineering standards across all phases.

## Mandatory Development Workflow
1. Develop each feature on an isolated branch (`feat/*`, `fix/*`, `chore/*`) branched off `main`.
2. Run full build, lint, and test checks (`/backend` Maven Java 21 tests, `/frontend` Next.js lint + production build, `/infra` config checks) before committing.
3. Commit with Conventional Commits, merge cleanly into `main`, and request user confirmation before starting the next phase.

## Active Project Rulebook (`.agent/rules/`)
Always consult and enforce the domain-specific rules in `.agent/rules/` when working on matching areas:
- [00-workflow-and-git.md](.agent/rules/00-workflow-and-git.md) — Git branching, quality gates, and phase transitions.
- [emil-design-eng.md](.agent/rules/emil-design-eng.md) — UI polish, micro-interactions, tactile states, and motion choreography (`emilkowalski/skills`).
- [anti-ui-slop.md](.agent/rules/anti-ui-slop.md) — Anti-slop UI governance, state completeness, and authentic layout patterns (`sickn33/agentic-awesome-skills`).
- [better-ui.md](.agent/rules/better-ui.md) — Surface hierarchy, optical alignment, radii, shadows, and icon precision (`sickn33/agentic-awesome-skills`).
- [better-accessibility.md](.agent/rules/better-accessibility.md) — WCAG 2.2 compliance, keyboard/focus navigation, ARIA semantics, and reduced motion (`sickn33/agentic-awesome-skills`).
- [api-security-best-practices.md](.agent/rules/api-security-best-practices.md) — Authentication, RBAC, input validation, rate limiting, and OWASP API security (`sickn33/agentic-awesome-skills`).
- [aws-s3.md](.agent/rules/aws-s3.md) — S3 Public Access Block, SSE encryption, least-privilege IAM policies, and presigned URL flows (`sickn33/agentic-awesome-skills`).
