# GitUpskill — Git Branching, Quality Gate & Architecture Rules

## 1. Branch-Per-Feature & Quality Gate Discipline
1. **Isolated Feature Branches:** Starting from Phase 2 onwards, every feature, bug fix, or infrastructure task MUST be developed on its own dedicated Git branch created from `main` (e.g., `feat/<feature-name>`, `fix/<issue-name>`, `chore/<task-name>`). Never commit feature work directly to `main`.
2. **Mandatory Quality Gate Before Commit:** Before committing changes on any branch, run all applicable automated verification suites:
   - **Backend (`/backend`):** Run `./mvnw clean test` (with Java 21) and verify zero compilation or test failures.
   - **Frontend (`/frontend`):** Run `npm run lint` and `npm run build` and verify zero TypeScript, ESLint, or Next.js build errors.
   - **Infrastructure (`/infra`):** Validate container/manifest definitions (e.g., `docker compose -f infra/docker-compose.yml config --quiet`).
3. **Commit, Merge & Phase Gate:**
   - Only when all checks pass cleanly, commit changes using Conventional Commits (`feat:`, `fix:`, `chore:`, `docs:`, `refactor:`, `test:`).
   - Merge the verified feature branch cleanly into `main`.
   - Confirm completion to the user and explicitly wait for user approval before advancing to the next phase.

## 2. Reference Skill Standards (`.agent/rules/`)
All code authored in GitUpskill MUST adhere to the reference engineering rules stored in `.agent/rules/`:
- **Frontend Craft & Motion:** `.agent/rules/emil-design-eng.md`, `.agent/rules/anti-ui-slop.md`, `.agent/rules/better-ui.md`
- **Accessibility (WCAG 2.2):** `.agent/rules/better-accessibility.md`
- **Backend & API Security:** `.agent/rules/api-security-best-practices.md`
- **Cloud Object Storage & IAM:** `.agent/rules/aws-s3.md`
