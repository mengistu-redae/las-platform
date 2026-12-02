# LAS Platform

A generic Land Administration System platform. The first deployment is one town; other towns deploy the same code with their own configuration.

## Source of truth
- Read `docs/system-design.md` before any change. It is the specification.
- If the code and the design disagree, stop and ask. Do not silently change the design's intent.
- Items marked [DECISION] are fixed. Items marked [OPEN] must not be guessed: use a clearly named placeholder setting and list it in your summary.

## Stack
- Backend: Java 21, Spring Boot 3, Spring Modulith, Maven (wrapper `./mvnw`), Spring Data JPA + Hibernate Spatial, Flyway.
- Frontend: React 18 + TypeScript + Vite, TanStack Query, Mantine, OpenLayers, i18next (Tigrinya, English).
- Data and services: PostgreSQL 16 + PostGIS, GeoServer, Keycloak, SeaweedFS (S3 gateway, replaces MinIO — ADR 0002), Docker Compose.
- Observability: OpenTelemetry, then VictoriaMetrics, VictoriaLogs and VictoriaTraces, with Grafana.

## Non-negotiable rules
- Generic names only: base package `org.las`, realm `las`, environment prefix `LAS_`. Never put a town name or code in code, schemas, seeds, tests or infrastructure. Town values belong only in `deployments/<town>/`.
- Respect module boundaries (design Section 4). Other modules may use only a module's `api` package. The Modulith verification test must pass.
- Never update or delete legal records or audit rows. Use the versioning helper.
- Every state change writes an audit event and has a test that asserts it.
- Every schema change is a new Flyway migration. Never edit an applied migration.
- Never hard-code a business value (fee, deadline, threshold, period, document list, message text). Read it from the `configuration` module.
- Protect every endpoint with a permission (`@RequiresPermission(object, action)`), never a role name. Apply scope filtering and personal-data masking.
- Workflow logic lives in step types and effect handlers, never in `if (serviceCode == ...)` branches.
- Never commit secrets. Use `.env` files and Docker secrets.

## How we work
- Build one milestone at a time from design Section 14. Do not start the next milestone until the current one's acceptance criteria pass.
- Before writing code for a milestone, propose a short plan: modules, migrations, endpoints, tests. Wait for approval.
- Finish with a summary: what was built, how each acceptance criterion was verified, and any [OPEN] items or deviations.
- Record significant design choices as an ADR in `docs/adr/`.

## Commands
- Backend checks: `./mvnw verify`
- Frontend checks: `npm run lint && npm test` (in `frontend/`)
- Full stack: `docker compose -f infra/docker-compose.yml up`
