# ADR 0001: Project skeleton and module layout (M1)

## Status

Accepted

## Context

Milestone M1 (`docs/system-design.md`, Section 14) asks for empty Spring Modulith modules, a
React/Vite frontend, a Docker Compose stack under generic `las-*` names, the Maichew jurisdiction
profile, and a CI pipeline with the town-name guard. A few mechanical decisions had to be made
that the design document doesn't spell out at the implementation level.

## Decisions

1. **Empty-module detection.** Spring Modulith detects a module from a direct sub-package of the
   base package that contains at least one class. To make all 15 modules (Section 4) detectable
   before any real code exists, each gets a `package-info.java` at its root and in each of its
   `api`, `domain`, `application`, `infrastructure`, `web` sub-packages. This also plants the
   layering convention from Section 13's `party` example repo tree before real classes land.

2. **No JPA/Flyway/DB wiring yet.** No module has an entity or migration in M1, so the API
   container starts without touching the database. Flyway, Hibernate Spatial and the Postgres
   driver are added when a module first needs a schema (M2, for `configuration`/`access`/`audit`).
   The `db` container (PostGIS) still starts in Compose so M2 can mount migrations immediately.

3. **Keycloak exposed directly, not through nginx.** The architecture diagram's end state routes
   all traffic through Nginx, but for the M1 skeleton the browser is redirected straight to
   Keycloak's own port for the OIDC login flow. Proxying Keycloak behind Nginx with a path prefix
   is deferred to the hardening milestone (M10).

4. **Generic OIDC client on the frontend.** The frontend uses `react-oidc-context` (standard
   OIDC), not a Keycloak-specific adapter, so the platform's identity provider could in principle
   be swapped without a frontend code change — consistent with the platform being reusable beyond
   one town's infrastructure choices. Keycloak (realm `las`) is still the IdP that is actually run.

5. **Town-name guard matches `maichew` case-insensitively but `MCW` only as a whole token.** A
   case-insensitive match on `MCW` collides with unrelated base64/hex content (lock file
   integrity hashes, generated IDs). `maichew` is an unambiguous word and stays case-insensitive;
   `MCW` is matched with word boundaries (`\bMCW\b`) to avoid false positives.

6. **Where a town value may legally live.** `docker-compose.yml` and `infra/.env.example` never
   name a town; they take a `LAS_DEPLOYMENT` variable with no default, set only in an untracked,
   gitignored `.env` file. This keeps the committed infra generic while still letting
   `docker compose up` mount `deployments/maichew/` locally.

## Consequences

- M2 will add a real `package-info.java`-replacing set of classes per module as business logic
  lands; the Modulith verification test (`ModuleStructureTest`) continues to pass throughout
  because it only checks boundaries, not module non-emptiness.
- Running the stack requires an operator-created `infra/.env` (from `infra/.env.example`) and a
  `deployments/<town>/.env` (from that town's `.env.example`) — neither is committed.
