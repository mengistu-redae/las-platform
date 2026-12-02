# Maichew LAS — System Design Proposal

Version 0.9 · 2 December 2026

## 1. Purpose and scope

This document specifies the software design of the Maichew Land Administration System (LAS). It is written to be handed to Claude Code (or a development team) as the build specification. It translates the approved project proposal into architecture, modules, data model, APIs, security rules and a milestone-by-milestone build plan. The software is built as a generic LAS platform that any town can deploy. Maichew is its first deployment, and nothing town-specific is written into the code (Section 13.1).

**In scope (version 1):** urban land registry and cadastre for Maichew town; transactions and workflow; fees and revenue rolls; records archive; public services (counter, SMS, certificate verification); reporting; integration with field data collection, GeoServer and outside agencies.

**Out of scope (version 1):** rural land register for peri-urban kebeles (interface only); online payments gateway (bank or mobile-money receipt references only); citizen self-service web portal with login (planned for version 2).

**How to use this with Claude Code**

1. Put this document in the repository root as `docs/system-design.md`, and create a short `CLAUDE.md` that points to it and to the coding standards in Section 13.
2. Build one milestone at a time from Section 14. Ask Claude Code to finish the acceptance criteria and tests of a milestone before starting the next.
3. Treat this document as the source of truth. When a design decision changes, update it here first, then in code.
4. Items marked **\[DECISION\]** are fixed. Items marked **\[OPEN\]** must be confirmed with the town before they are built (Section 15).

## 2. Technology stack by layer

The stack is open source end to end and runs on one on-premise server under Docker Compose. A small IT team in the land office can operate it, and it keeps working when the internet is down.

| Layer | Technology \[DECISION\] | Notes |
| --- | --- | --- |
| Presentation (staff web app, public counter) | React 18 + TypeScript, Vite, React Router, TanStack Query, React Hook Form + Zod, Mantine UI, OpenLayers for maps, i18next (Tigrinya, English) | Single-page app served by Nginx |
| Field collection | QField on Android tablets, with QFieldCloud self-hosted or a file-based sync to a staging schema | Offline drawing of parcels on drone imagery |
| API / application | Java 21 LTS, Spring Boot 3.x, Spring Modulith, Spring Web (REST), Spring Data JPA + Hibernate Spatial, Spring Security (OAuth2 resource server), Bean Validation, MapStruct | Modular monolith; one deployable JAR |
| Workflow | Service catalogue: each service is assembled in the database from a library of coded step types, and the state machine is generated from it (Section 6.6); no BPMN engine | Keeps the logic testable and visible |
| Domain events | Spring Modulith application events with the JDBC event publication registry (transactional outbox) | Reliable inter-module events without a message broker |
| Background jobs | Spring Scheduling + ShedLock (database lock) | Overdue alerts, SMS retries, nightly reports |
| Identity | Keycloak (OIDC / OAuth2), realm `las` | Authentication, MFA, lockout and session policy; authorisation (roles, scopes, conflict rules) is decided by the LAS access module (Section 8) |
| Database | PostgreSQL 16 + PostGIS 3.4 | One database, several schemas |
| Migrations | Flyway | Versioned SQL in each module |
| Map services | GeoServer 2.x publishing OGC WMS / WFS / WMTS from PostGIS | Read-only to outside agencies |
| Document storage | SeaweedFS (S3-compatible gateway), on the same server | Scanned deeds, photos, generated certificates |
| Reports and certificates | Admin-editable logic-less Mustache templates rendered to PDF with OpenHTMLtoPDF; QR codes with ZXing | Tigrinya fonts embedded (Noto Sans Ethiopic) |
| Notifications | `SmsGateway` port with pluggable adapters (HTTP bulk SMS provider; console adapter for dev) | Queued with retries |
| Observability | OpenTelemetry (Java agent on the API; OTel browser SDK in the SPA) → OpenTelemetry Collector → VictoriaMetrics (metrics), VictoriaLogs (logs), VictoriaTraces (traces); vmalert for alert rules; Grafana for dashboards | One OTLP pipeline for all three signals; Spring Boot Actuator kept for health checks |
| Build and quality | Maven 3.9 with Maven Wrapper (./mvnw), Spring Boot parent POM, JaCoCo coverage, JUnit 5, Testcontainers, ArchUnit + Modulith verification, Spotless, Checkstyle; frontend: ESLint, Prettier, Vitest, Playwright | CI on GitHub Actions or GitLab CI |
| Runtime | Docker Compose on Ubuntu Server 24.04 LTS; Nginx reverse proxy with TLS | Single server, plus an off-site backup target |

**Document storage changed from MinIO to SeaweedFS in M1** (ADR 0002, `docs/adr/0002-document-storage-seaweedfs-instead-of-minio.md`): by December 2026 MinIO's container images were no longer freely pullable from Docker Hub, quay.io or ghcr.io (subscription-gated or removed outright). SeaweedFS's S3 gateway is a drop-in replacement for every use in this document: same bucket model (`las-documents`, `las-certificates`, `las-imports`, Section 13.1), same S3 API surface for the `documents` module's client (Section 4).

## 3. Architecture overview

The LAS is a layered, modular monolith. One Spring Boot application owns all business rules and is the only writer to the database. Map services, identity and file storage run beside it as separate containers.

```mermaid
flowchart TB
  subgraph Clients
    A[Staff browser<br/>React + TypeScript SPA]
    B[Field tablets<br/>QField, offline sync]
    C[Public, courts, banks<br/>verify codes, extracts]
  end
  N[Nginx: TLS, serves SPA, reverse proxy]
  K[Keycloak<br/>OIDC, roles, MFA]
  API[Spring Boot API - Java 21<br/>15 Spring Modulith modules<br/>web / application / domain / infrastructure]
  G[GeoServer<br/>WMS, WMTS, WFS]
  M[(SeaweedFS<br/>scans, photos, certificates)]
  DB[(PostgreSQL 16 + PostGIS<br/>LADM schemas, hash-chained audit)]
  SMS[SMS gateway]
  NAT[National urban registry]
  QMS[Queue management system]
  BK[Off-site encrypted backup]
  A --> N
  B --> N
  C --> N
  N --> K
  N --> API
  N --> G
  API -->|only writer| DB
  API --> M
  G -->|read-only views| DB
  API -.adapter.-> SMS
  API -.adapter.-> NAT
  QMS -->|reserve number, status| N
  API -.webhook.-> QMS
  DB -.pgBackRest.-> BK
```

All traffic enters through Nginx. Only the API writes to PostgreSQL; GeoServer reads published views, and outside systems are reached through adapters.

**Layering rules \[DECISION\]**

- **Presentation** (React SPA) talks only to the REST API under `/api/v1`, and reads base maps from GeoServer through the same Nginx host.
- **Application layer** (Spring controllers and application services) handles validation, authorisation and transactions. Controllers never touch repositories directly.
- **Domain layer** (entities, value objects, domain services, state machines) holds the rules. It has no dependency on Spring Web or on infrastructure.
- **Infrastructure layer** (JPA repositories, SeaweedFS S3 client, SMS adapters, PDF generation) implements ports defined by the domain (hexagonal style).
- **Data layer:** PostgreSQL + PostGIS. GeoServer has a **read-only** database role and reads published views only.
- **Inter-module communication** uses each module's public API package or domain events. Direct access to another module's internals fails the build (Spring Modulith verification).

## 4. Module design

The backend is split into fifteen Spring Modulith modules under `org.las`. Each owns its tables (its own PostgreSQL schema), exposes a small public API, and publishes events other modules can listen to.

| Module | Responsibility | Owns (schema) | Publishes events | Listens to |
| --- | --- | --- | --- | --- |
| `party` | Persons, groups, organisations, contact details, identity documents | `party` | `PartyRegistered`, `PartyUpdated` | — |
| `cadastre` | Spatial units (parcels, buildings), boundaries, survey sources, parcel history, national parcel ID | `cadastre` | `ParcelCreated`, `ParcelGeometryChanged`, `ParcelSplit`, `ParcelMerged` | `TransactionRegistered` |
| `registry` | Basic administrative units, rights, restrictions, responsibilities (RRR), shares, holding history | `registry` | `RightRegistered`, `RightTerminated`, `RestrictionAdded`, `RestrictionReleased` | `TransactionRegistered` |
| `transactions` | Applications (transfer, inheritance, subdivision, mortgage, court order, correction), state machines, queues, service-time limits, public notice | `txn` | `ApplicationSubmitted`, `ApplicationApproved`, `TransactionRegistered`, `ApplicationRejected`, `ApplicationOverdue` | `PaymentConfirmed`, `ObjectionLodged` |
| `adjudication` | Systematic registration campaigns, field data import from QField, claims, public display, objections | `adj` | `ClaimAccepted`, `ObjectionLodged`, `DisplayPeriodClosed` | — |
| `fees` | Fee schedule, assessments, payment receipts (bank or mobile-money reference), lease schedules, arrears, property-tax rolls | `fees` | `FeeAssessed`, `PaymentConfirmed` | `ApplicationSubmitted`, `RightRegistered` |
| `documents` | Upload, scanning metadata, storage in SeaweedFS, linking documents to parcels and transactions, LADM *source* records | `doc` | `DocumentAttached` | — |
| `certificates` | Holding certificates and certified extracts as PDF, QR verification codes, public verification endpoint | `cert` | `CertificateIssued`, `CertificateRevoked` | `TransactionRegistered` |
| `notifications` | SMS queue, templates (Tigrinya / English), retries, delivery status | `notif` | — | `ApplicationSubmitted`, `ApplicationApproved`, `TransactionRegistered`, public-notice events |
| `audit` | Append-only, hash-chained audit log of every state change; integrity verification job | `audit` | `AuditChainBroken` | All domain events + JPA entity listeners |
| `reporting` | KPIs, dashboards, quarterly service statistics, data exports and integration feeds | `rpt` (views) | — | Reads published views |

Four modules are not in the table above. The module `references` (schema `ref`), issues every reference number and QR token, resolves scans, and records links between a number and the applicant, documents, payments and outputs. It publishes `ReferenceReserved`, `ReferenceActivated` and `ReferenceExpired`, and listens to `ApplicationSubmitted`, `DocumentAttached`, `PaymentConfirmed` and `CertificateIssued` (Section 9.4).

The module `migration` (schema `mig`) runs the legacy record pipeline, from inventory to promotion, and keeps provenance for every migrated record (Section 9.5). It publishes `MigrationBatchImported` and `MigrationRecordPromoted`, and reuses the staging and validation services shared with `adjudication`.

The module `access` (schema `iam`) holds the role model from Annex B: roles, permission ticks, segregation-of-duties rules, job bundles and the scoped, time-limited user assignments. It also runs the request–approve–grant flow, access reviews and expiry, and it turns a user's assignments into permissions, scopes and personal-data levels at sign-in (Sections 8.1 and 8.5). It publishes `AssignmentActivated`, `AssignmentExpired` and `SodConflictFlagged`.

The module `configuration` (schema `cfg`) holds the settings register, module and service switches, and admin-editable templates (the role model itself is in the \`access\` module, Section 8). Every other module reads its business values from it through typed accessors (Section 4.1). It publishes `SettingActivated`, `FeatureToggled`, `PermissionMatrixChanged` and `TemplateActivated`.

### 4.1 Configuration model \[DECISION\]

The LAS is settings-driven within legal guardrails. Business values, services, document lists, templates, switches and role permissions are configured by authorised administrators without a code release. The rules that protect the legal integrity of the register are code only and can never be switched off.

**Three tiers**

| Tier | What | Who changes it | Examples |
| --- | --- | --- | --- |
| 1. Admin settings (screens) | Values, lists, templates, switches, permission grouping | Proposed by one admin, confirmed by a second (two-person rule) | Fees, notice period, service deadlines, approval thresholds, document checklists, parcel claim rules, SMS / certificate / notice templates, number formats, land-use categories, duplicate-matching sensitivity, dashboard targets, module and service on/off |
| 2. Service assembly (screens) | New or changed services built from the coded step library | Proposed by a manager, confirmed by a second manager | A new "lease renewal" service; adding a survey step to inheritance (Section 6.6) |
| 3. Code only (never settings) | Legal-integrity rules | Developers, through review and release | No update/delete of legal records; audit hash chain; approvers distinct from the maker; shares sum to 1; parcel locking and re-validation; status dimensions; LADM model; every rights-changing service must include verification and an approval chain |

**Settings register**

```sql
CREATE TABLE cfg.setting_definition (          -- defined in code, seeded by Flyway
  key              VARCHAR(80) PRIMARY KEY,     -- e.g. notice.period.days
  data_type        VARCHAR(20) NOT NULL,        -- INT, DECIMAL, BOOLEAN, TEXT, LIST, JSON
  json_schema      JSONB NOT NULL,              -- validation (min, max, enum, structure)
  allowed_scopes   VARCHAR(60) NOT NULL,        -- GLOBAL, KEBELE, SERVICE
  category         VARCHAR(40) NOT NULL,        -- LEGAL, FEES, WORKFLOW, GIS, NOTIFICATION, INTEGRATION, UI
  legal_reference_required BOOLEAN NOT NULL,
  default_value    JSONB NOT NULL,
  description_en   TEXT NOT NULL, description_ti TEXT NOT NULL
);

CREATE TABLE cfg.setting_value (
  id               UUID PRIMARY KEY,
  key              VARCHAR(80) NOT NULL REFERENCES cfg.setting_definition(key),
  scope_type       VARCHAR(10) NOT NULL,        -- GLOBAL, KEBELE, SERVICE
  scope_id         VARCHAR(40),                 -- kebele code or service code
  value            JSONB NOT NULL,
  legal_reference  TEXT,                        -- proclamation / directive / decision; required for LEGAL
  reference_doc_id UUID,                        -- attached decision letter
  effective_from   TIMESTAMPTZ NOT NULL,
  effective_to     TIMESTAMPTZ,
  version          INT NOT NULL,
  status           VARCHAR(25) NOT NULL,        -- DRAFT, PENDING_CONFIRMATION, ACTIVE, SUPERSEDED, REJECTED
  proposed_by      VARCHAR(64) NOT NULL,
  confirmed_by     VARCHAR(64),
  reason           TEXT NOT NULL,
  CHECK (confirmed_by IS NULL OR confirmed_by <> proposed_by)
);
```

- **Resolution:** the most specific scope wins (SERVICE, then KEBELE, then GLOBAL), among values ACTIVE at the given time. Code reads settings only through typed accessors, for example `settings.get(NOTICE_PERIOD_DAYS, ctx)`. Values are cached and refreshed on `SettingActivated`.
- **Snapshot at submission:** an application stores the service-definition version and every setting value it depends on when it is submitted (`txn.application.config_snapshot`). A later change to a fee, deadline or notice period applies only to new applications. The approval steps of Section 6.4 follow the same rule.
- **Validation:** every value is checked against its JSON Schema. LEGAL settings cannot be confirmed without a legal reference.

**Example settings (initial values are defaults, to be confirmed)**

| Key | Default | Category |
| --- | --- | --- |
| `notice.period.days` | 15 | LEGAL |
| `notice.period.working_days_only` | false | LEGAL |
| `sla.step.<stepType>.working_days` | per step | WORKFLOW |
| `reservation.expiry.working_days` | 1 | WORKFLOW |
| `topology.overlap.tolerance_m2` | 0.5 | GIS |
| `lineage.area.tolerance_pct.<accuracyClass>` | 1–5 | GIS |
| `parcel.claim.matrix` | Section 6.5 table | WORKFLOW |
| `migration.match.name_similarity` | 0.85 | WORKFLOW |
| `reference.format.<refType>` | Section 9.4 patterns | UI |
| `sms.enabled`, `sms.quiet_hours` | true, 21:00–07:00 | NOTIFICATION |
| `integration.qms.rate_limit_per_min` | 60 | INTEGRATION |
| `dashboard.target.<kpi>` | proposal targets | UI |

Fees and approval rules have their own structured tables (`fees.fee_rule`, `txn.approval_rule`), with the same versioning, effective-date and two-person controls.

**Module and service switches.** `cfg.feature (key, enabled, scope_type, scope_id, effective_from, proposed_by, confirmed_by)` turns optional modules (`module.adjudication`, `module.migration`, later `module.disputes`), services (`service.MORTGAGE`) and integrations (`integration.qms.webhook`) on or off. A disabled feature hides its menus and returns `403 FEATURE_DISABLED` from its endpoints, and its data is kept. The core modules can never be disabled: `party`, `cadastre`, `registry`, `transactions`, `documents`, `audit`, `references`, `configuration` and `access`.

**Role–permission matrix.**

- Permissions (business object × action) are defined in code. Roles, permission ticks, conflict rules and job bundles are Annex B data held in the `access` module (Section 8.1).
- Admins never edit roles one by one in production. A change to the role model is a new Annex B version, imported as a configuration package and approved by `SYS_Access_Approver`.
- Endpoints check permissions (`@RequiresPermission(object, action)`), never role names. The conflict rules are checked on every assignment.

**Admin-editable templates.**

- **Format:** certificates, extracts, receipts, public notices and SMS messages use logic-less Mustache templates, stored in `cfg.template (code, channel, language, version, body, status, proposed_by, confirmed_by)`. They are rendered to HTML and then to PDF with OpenHTMLtoPDF, using embedded Ethiopic fonts.
- **Safety:** templates can only insert values from a whitelist for each template, plus simple sections; they cannot run code.
- **Before publishing:** every version has a preview with sample data and needs two-person confirmation. Issued documents record which template version produced them.

**Who changes what**

| Change | Prepares | Approves |
| --- | --- | --- |
| Fee and tariff tables, waiver rules | `REV_Tariff_Admin` (Finance Head) | `REV_Tariff_Approver` (Office Head), with an effective date |
| Service catalogue, document types, lookup lists, approval rules, templates, feature switches, technical settings | `SYS_Config_Admin` (ICT Officer) | `SYS_Config_Approver` (proposed, Section 8.1; Office Head until then). LEGAL settings also need the legal reference |
| Base maps, coordinate system, kebele and block boundaries, parcel numbering | `CAD_Reference_Admin` (GIS Officer) | `SYS_Config_Approver` |
| Role model (new Annex B version) | `SYS_User_Admin` prepares the import | `SYS_Access_Approver` (Office Head); auditor notified |
| A user's access | Line manager requests | `SYS_Access_Approver` approves; `SYS_User_Admin` grants (Section 8.5) |
| Security settings (keys, backups, monitoring) | `SYS_Security_Admin` | `SYS_Config_Approver` |

**Admin screens.** A settings browser by category with descriptions in Tigrinya and English; version history with side-by-side comparison; an approval inbox for pending changes; an impact preview (which services, kebeles and future applications a change affects); and export and import of a signed configuration package (YAML with checksum), so a tested configuration can move from the test system to production unchanged.

A shared kernel module (`shared`) holds only cross-cutting types: `ParcelId`, `Money` (ETB), `EthiopianDate` conversion, error model and base auditing. It must stay small.

## 5. Data model (ISO 19152 LADM)

The schema implements the four LADM core packages (Party, Administrative, Spatial Unit, Surveying and Representation), adapted to Ethiopian urban tenure. Every legal record is versioned in time rather than overwritten.

### 5.1 LADM mapping

| LADM class | LAS table | Notes |
| --- | --- | --- |
| LA\_Party | `party.party` | Type: NATURAL\_PERSON, GROUP, NON\_NATURAL (company, public body) |
| LA\_GroupParty | `party.group_member` | Spouses, heirs, associations; share per member |
| LA\_BAUnit | `registry.ba_unit` | The "holding": groups rights that apply together |
| LA\_RRR (Right) | `registry.rrr` with `rrr_class = RIGHT` | LEASE\_HOLD, OLD\_POSSESSION (permit holding), CONDOMINIUM\_UNIT, GOVERNMENT\_USE, CUSTOMARY\_CLAIM |
| LA\_RRR (Restriction) | `registry.rrr` with `rrr_class = RESTRICTION` | MORTGAGE, COURT\_INJUNCTION, CAVEAT, PLANNING\_RESERVE, DISPLACEMENT\_PROTECTION |
| LA\_RRR (Responsibility) | `registry.rrr` with `rrr_class = RESPONSIBILITY` | LEASE\_PAYMENT, BUILDING\_DEADLINE |
| LA\_SpatialUnit | `cadastre.spatial_unit` | Parcel polygon (later: building, condominium unit) |
| LA\_BoundaryFaceString / LA\_Point | `cadastre.boundary_point` | Survey points, with source and accuracy class |
| LA\_AdministrativeSource / LA\_SpatialSource | `doc.source` | Contract, court decision, adjudication record, survey plan |
| VersionedObject (begin/end lifespan) | `valid_from`, `valid_to`, `version` on all legal tables | Current record: `valid_to IS NULL` |

### 5.2 Key tables (illustrative DDL)

```sql
-- Coordinate system: EPSG:20137 (Adindan / UTM zone 37N) for storage [OPEN: confirm with EGII]
CREATE EXTENSION IF NOT EXISTS btree_gist;   -- for temporal exclusion constraints

CREATE TABLE cadastre.spatial_unit (
  id                 UUID PRIMARY KEY,
  national_parcel_id VARCHAR(40) UNIQUE,       -- national unique code (Proclamation 1381/2017 E.C.); new code for every child parcel
  local_parcel_no    VARCHAR(30) NOT NULL,     -- {TOWN}-{kebele}-{seq}, e.g. MCW-03-0457 in Maichew
  display_alias      VARCHAR(40),              -- optional, e.g. MCW-03-0457-A; never used as a key
  legacy_parcel_nos  TEXT[],                   -- numbers from old registers, searchable
  kebele_code        VARCHAR(10) NOT NULL,
  geom               geometry(MultiPolygon, 20137) NOT NULL,
  area_m2            NUMERIC(12,2) GENERATED ALWAYS AS (ST_Area(geom)) STORED,
  accuracy_class     VARCHAR(20) NOT NULL,     -- IMAGERY_FFP, GNSS_SURVEY, TOTAL_STATION, LEGACY_DIGITISED
  survey_source_id   UUID,                     -- survey plan / adjudication record (doc.source)
  surveyor_id        UUID,                     -- party id of the responsible surveyor
  survey_date        DATE,
  land_use           VARCHAR(30),              -- land-use status (Section 5.4)
  lifecycle_status   VARCHAR(20) NOT NULL,     -- PROVISIONAL, UNDER_ADJUDICATION, REGISTERED, RETIRED (Section 5.4)
  origin             VARCHAR(20) NOT NULL,     -- ADJUDICATION, LEGACY_MIGRATION, SUBDIVISION, CONSOLIDATION, CORRECTION
  version            INT NOT NULL DEFAULT 1,
  valid_from         TIMESTAMPTZ NOT NULL DEFAULT now(),
  valid_to           TIMESTAMPTZ,
  created_by         VARCHAR(64) NOT NULL
);
CREATE INDEX ON cadastre.spatial_unit USING GIST (geom);

-- Parcel genealogy (Section 5.5)
CREATE TABLE cadastre.parcel_lineage (
  id                UUID PRIMARY KEY,
  parent_id         UUID NOT NULL REFERENCES cadastre.spatial_unit(id),
  child_id          UUID NOT NULL REFERENCES cadastre.spatial_unit(id),
  lineage_type      VARCHAR(25) NOT NULL,      -- SUBDIVISION, CONSOLIDATION, BOUNDARY_CORRECTION, RENUMBERING, MIGRATION_RECONCILIATION
  transaction_id    UUID NOT NULL,
  source_id         UUID NOT NULL,
  area_transferred_m2 NUMERIC(12,2),
  created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
  created_by        VARCHAR(64) NOT NULL,
  CHECK (parent_id <> child_id),
  UNIQUE (parent_id, child_id, transaction_id)
);

CREATE TABLE registry.ba_unit (
  id              UUID PRIMARY KEY,
  holding_no      VARCHAR(30) UNIQUE NOT NULL,
  holding_status  VARCHAR(20) NOT NULL,         -- ACTIVE, SUSPENDED, TERMINATED (Section 5.4)
  valid_from      TIMESTAMPTZ NOT NULL,
  valid_to        TIMESTAMPTZ
);

-- Holding <-> parcel: many-to-many and time-versioned (one holding may cover several parcels;
-- a parcel may belong to several holdings, e.g. condominium common areas)
CREATE TABLE registry.ba_unit_spatial_unit (
  ba_unit_id        UUID NOT NULL REFERENCES registry.ba_unit(id),
  spatial_unit_id   UUID NOT NULL,              -- reference by id only (cross-module)
  relationship_type VARCHAR(30) NOT NULL,       -- PRINCIPAL_PARCEL, ADDITIONAL_PARCEL, CONDOMINIUM_UNIT, COMMON_AREA_SHARE
  transaction_id    UUID NOT NULL,
  valid_from        TIMESTAMPTZ NOT NULL,
  valid_to          TIMESTAMPTZ,
  PRIMARY KEY (ba_unit_id, spatial_unit_id, valid_from),
  EXCLUDE USING gist (ba_unit_id WITH =, spatial_unit_id WITH =,
                      tstzrange(valid_from, valid_to) WITH &&)
);

CREATE TABLE registry.rrr (
  id              UUID PRIMARY KEY,
  ba_unit_id      UUID NOT NULL REFERENCES registry.ba_unit(id),
  rrr_class       VARCHAR(15) NOT NULL,        -- RIGHT, RESTRICTION, RESPONSIBILITY
  rrr_type        VARCHAR(40) NOT NULL,        -- from the validated legal tenure model [OPEN]
  lease_start     DATE, lease_end DATE, lease_price_etb NUMERIC(14,2),
  source_id       UUID NOT NULL,               -- legal basis (doc.source)
  transaction_id  UUID,                        -- txn that created it
  valid_from      TIMESTAMPTZ NOT NULL,
  valid_to        TIMESTAMPTZ,
  version         INT NOT NULL DEFAULT 1
);

-- Holder <-> right: time-versioned, so every past holder and share stays traceable
CREATE TABLE registry.rrr_party (
  id              UUID PRIMARY KEY,
  rrr_id          UUID NOT NULL REFERENCES registry.rrr(id),
  party_id        UUID NOT NULL,
  role            VARCHAR(20) NOT NULL,        -- HOLDER, CO_HOLDER, MORTGAGEE, GUARDIAN
  share_num       INT, share_den INT,          -- fractional share of this party
  source_id       UUID NOT NULL,
  transaction_id  UUID NOT NULL,
  version         INT NOT NULL DEFAULT 1,
  valid_from      TIMESTAMPTZ NOT NULL,
  valid_to        TIMESTAMPTZ,
  EXCLUDE USING gist (rrr_id WITH =, party_id WITH =, role WITH =,
                      tstzrange(valid_from, valid_to) WITH &&)
);
CREATE INDEX ON registry.rrr_party (party_id) WHERE valid_to IS NULL;
```

### 5.3 Data rules \[DECISION\]

- **No updates or deletes on legal records.** A change closes the current version (`valid_to = now()`) and inserts a new one in the same database transaction, linked to the transaction and source that caused it.
- **Spatial integrity.** Registered parcels must not overlap by more than a configurable tolerance (default 0.5 m²). Topology is checked on every geometry change.
- **Joint spousal holding.** Married applicants are registered as co-holders by default. Opting out requires an explicit recorded reason and a supervisor's approval.
- **Dates.** Stored in UTC (Gregorian). Displayed in the Ethiopian calendar by default, with Gregorian on request.
- **Identifiers.** UUIDs internally. Human-readable `local_parcel_no` and `holding_no`. `national_parcel_id` is filled when the national scheme issues it \[OPEN: format and issuing service\].

* **Share integrity.** At any moment, the active shares of the holders of one right must sum to exactly 1. This is checked in the domain service and by a deferred constraint trigger at commit.
* **Legal tenure model.** The values of `rrr_type` are not final. They must come from the legal tenure model produced in Phase 0 (urban leasehold, old possession, government and public-purpose land, condominium, restrictions, informal or disputed holdings, expropriation). They are stored as reference data, not Java enums, so they can change without a code release.

### 5.4 Separate status dimensions \[DECISION\]

A parcel's physical life, its legal holding, any dispute, the application, the certificate and land use are different things. Each has its own status field and is never folded into one.

| Dimension | Where stored | Values | Notes |
| --- | --- | --- | --- |
| Parcel lifecycle | `cadastre.spatial_unit.lifecycle_status` | PROVISIONAL → UNDER\_ADJUDICATION → REGISTERED → RETIRED | A subdivided or consolidated parcel becomes RETIRED (kept as history). Its children start as REGISTERED. Parcels never move back from RETIRED |
| Legal holding | `registry.ba_unit.holding_status` | ACTIVE, SUSPENDED, TERMINATED | SUSPENDED when a court freezes the holding; TERMINATED after expropriation, surrender or consolidation |
| Dispute | Derived view `registry.v_dispute_status` | NONE, OBJECTION\_PENDING, IN\_COURT, RESOLVED | Calculated from open objections and active COURT\_INJUNCTION / CAVEAT restrictions. A disputed parcel stays REGISTERED |
| Application | `txn.application.status` | Section 6 | Workflow only |
| Certificate | `cert.certificate.status` | ISSUED, SUPERSEDED, REVOKED | One current certificate per holding |
| Land use | `cadastre.spatial_unit.land_use` + planning reference | Residential, commercial, mixed, public, etc. \[OPEN: town classification\] | Changes are versioned with the parcel |

The staff app shows each dimension as its own badge on the parcel panel.

### 5.5 Parcel genealogy and the parcel dossier

Every subdivision, consolidation, boundary correction, renumbering or migration reconciliation writes rows to `cadastre.parcel_lineage`, in the same database transaction that retires the parents and creates the children.

- **Area check:** the children's total area must equal the parents' total area within the tolerance of the accuracy class. Otherwise the change needs a correction approval.
- **Numbering:** children always get new national parcel IDs. A suffix such as `-A` / `-B` may be stored as a `display_alias` only.
- **Lineage API:** `GET /api/v1/parcels/{id}/lineage?direction=ancestors|descendants|both` uses a recursive query and returns a tree with the transaction and date for each step.
- **Parcel dossier:** `GET /api/v1/parcels/{id}/dossier` returns everything an officer needs for a boundary dispute: current and all previous boundaries (geometry versions); current, previous and legacy parcel numbers; the subdivision/consolidation tree; surveyor, survey date, accuracy class and survey evidence documents for each version; all holders and rights over time; and every related transaction, objection and court order. The parcel explorer shows the dossier as a timeline with a before-and-after map comparison of boundaries.

## 6. Core workflows

Every service is an *application* that moves through an explicit state machine. Each transition checks the user's role, is logged in the audit chain, and starts the service-time clock for the next step. The transfer workflow below is the template; the other application types reuse its states with different checks.

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> SUBMITTED: Front Desk Officer (FO_Intake_User)
  SUBMITTED --> FEE_ASSESSED: Revenue Officer (REV_Assessment_User)
  FEE_ASSESSED --> PAID: Finance Officer (REV_Payment_Verifier)
  PAID --> VERIFIED: Registration Officer, maker (REG_Transfer_User)
  VERIFIED --> PUBLIC_NOTICE: system, SMS to holders
  PUBLIC_NOTICE --> ON_HOLD: objection
  ON_HOLD --> PUBLIC_NOTICE: resolved
  PUBLIC_NOTICE --> IN_APPROVAL: system, after 15 days, steps from approval policy
  IN_APPROVAL --> IN_APPROVAL: Registrar (REG_Transfer_Approver), then REG_Senior_Approver if policy
  IN_APPROVAL --> APPROVED: last required level approves
  APPROVED --> REGISTERED: system
  REGISTERED --> CERTIFICATE_ISSUED: Certificate Officer (REG_Certificate_Issuer), released sheet
  CERTIFICATE_ISSUED --> [*]
  note right of DRAFT: No self-approval; payment and legal-hold gates. Any open state -> RETURNED or REJECTED (reason required)
```

The approval chain is a supervisor (checker) plus up to two more levels when the policy in Section 6.4 requires them. Every approver must be a different person from the verifier and from each other, and an objection during the notice period stops the case until it is resolved.

### 6.1 Transfer (sale or gift) transitions

| From | To | Who (Annex B role) | Guard conditions |
| --- | --- | --- | --- |
| DRAFT | SUBMITTED | `FO_Intake_User` (Front Desk Officer) | Applicant identity verified; parties identified; parcel exists and is REGISTERED; required documents attached |
| SUBMITTED | FEE\_ASSESSED | `REV_Assessment_User` (Revenue Officer); the system calculates from approved tariffs | Fee calculated from the active tariff version |
| FEE\_ASSESSED | PAID | `REV_Payment_Verifier` (Finance Officer) | Bank or treasury receipt verified; verifier is not the assessor |
| PAID | VERIFIED | `REG_Transfer_User` (Registration Officer, maker), within assigned kebele | Transfer prepared; no blocking restriction; seller is the current holder; consent of all right holders, including spouses, recorded; snapshot taken for re-validation |
| VERIFIED | PUBLIC\_NOTICE | System | Notice published; SMS sent to every current holder |
| PUBLIC\_NOTICE | ON\_HOLD | `REG_Transfer_User` | Objection lodged within the notice period |
| PUBLIC\_NOTICE | IN\_APPROVAL | System | Notice period elapsed without objection; approval steps generated from the approval policy (Section 6.4) |
| IN\_APPROVAL | IN\_APPROVAL | Approver for the current level | Level 1 is `REG_Transfer_Approver` (Registrar). Higher levels (`REG_Senior_Approver`) are added by policy |
| IN\_APPROVAL | APPROVED | Approver for the last level | Payment verified, no legal hold, consents complete; every approver differs from the intake officer, the maker, the last editor and each other (AC-02, AC-06) |
| APPROVED | REGISTERED | System | New RRR versions written atomically; old versions closed |
| REGISTERED | CERTIFICATE\_ISSUED | `REG_Certificate_Issuer` (Certificate Officer) | Printed on a serial-numbered sheet released by `REG_Certificate_Custodian`; issuer is not the approver; old certificate revoked |
| Any open state | RETURNED / REJECTED | The maker or any approver of the case | A reason code is required; a rejection at any approval level ends the chain |

### 6.2 Application types in version 1

| Type | Differences from transfer |
| --- | --- |
| Inheritance | Court or kebele succession document required; shares split among heirs; guardian for minors |
| Subdivision / merger | Surveyor step to create new geometries; topology check; planning approval reference |
| Mortgage registration / release | No public notice; bank as MORTGAGEE party; restriction added or closed |
| Court order | Registered directly by a supervisor from a court decision; can freeze the parcel (DISPUTED) |
| Lease payment / renewal | Handled in `fees`; updates the lease responsibility |
| Correction of error | Two-person approval; original version kept; reason and evidence mandatory |
| First registration (adjudication) | Comes from the `adjudication` module after the public display period closes |

### 6.3 Service-time limits

Each state has a configurable limit, in working days, following the Ethiopian calendar and public holidays. A nightly job raises `ApplicationOverdue` when a limit is breached. Overdue items appear on the supervisor dashboard and in the quarterly published statistics.

### 6.4 Multi-level approval policy

Every application needs at least one checker approval. Higher-risk cases need one or two more approvals, set by a policy table the town can adjust without code changes. When an application enters IN\_APPROVAL, the policy engine checks the active rules and creates an ordered list of approval steps. The steps are fixed at that moment, so a later rule change does not affect cases already in progress.

**Default rules \[OPEN: thresholds to be set by the town\]**

| Rule code | Applies to | Condition | Extra approvals after level 1 (the service's `*_Approver`) |
| --- | --- | --- | --- |
| `HIGH_VALUE` | Transfer, inheritance | Declared or assessed value of at least ETB \[X\] | Level 2: `REG_Senior_Approver` |
| `PROTECTED_HOLDER` | All types | Parcel has a DISPLACEMENT\_PROTECTION restriction, or a holder is a minor or under guardianship | Level 2: `REG_Senior_Approver` |
| `RIGHTS_CORRECTION` | Correction | Correction changes a holder, a share or a right type | Level 2: a second `REG_Correction_Approver`; level 3: `REG_Senior_Approver` |
| `GEOMETRY_CORRECTION` | Correction | Correction changes geometry only | Level 2: a second `REG_Correction_Approver` (after `CAD_Survey_Approver` in the survey step) |
| `GOVERNMENT_LAND` | All types | Parcel held under GOVERNMENT\_USE | Level 2: `REG_Senior_Approver` |
| `REPEAT_TRANSFER` | Transfer | Same parcel transferred within the last 12 months, or the same buyer in 3 or more transfers within 6 months | Level 2: `REG_Senior_Approver` |
| `LARGE_SUBDIVISION` | Subdivision | Creates more than 5 new parcels | Level 2: `REG_Senior_Approver` |

**Engine rules \[DECISION\]**

- **Sequential.** Level *n*+1 opens only after level *n* approves. At most 3 levels. When several rules match, the steps are merged and the highest requirement per level wins.
- **Distinct people.** Each approver must differ from the maker and from every other approver on the same application. Violations fail with `MAKER_CHECKER_VIOLATION`.
- **Role-based queues.** Each pending step appears in the work queue of the role it requires, and has its own service-time limit.
- **Conditions are typed, not free text.** Each condition type (`VALUE_AT_LEAST`, `PARCEL_HAS_RESTRICTION`, `CORRECTION_SCOPE`, `PARCEL_RIGHT_TYPE`, `REPEAT_TRANSFER`, `SUBDIVISION_COUNT`) is a Java class implementing `ApprovalCondition`, with its own unit tests. Rules only set parameters. No expressions or scripts are stored in the database.
- **Policy changes need two people.** A MANAGER proposes a rule change with an effective date. It takes effect only after a different MANAGER confirms it. Every version is kept and audited, and policy changes are reported to the Steering Committee each quarter.

**Tables**

```sql
CREATE TABLE txn.approval_rule (
  id               UUID PRIMARY KEY,
  code             VARCHAR(40) NOT NULL,
  application_types VARCHAR(200) NOT NULL,     -- e.g. 'TRANSFER,INHERITANCE'
  condition_type   VARCHAR(40) NOT NULL,       -- one of the typed conditions
  condition_params JSONB NOT NULL,             -- e.g. {"minValueEtb": 5000000}
  extra_levels     JSONB NOT NULL,             -- e.g. [{"level":2,"role":"MANAGER"}]
  active           BOOLEAN NOT NULL,
  version          INT NOT NULL,
  valid_from       TIMESTAMPTZ NOT NULL,
  valid_to         TIMESTAMPTZ,
  proposed_by      VARCHAR(64) NOT NULL,
  confirmed_by     VARCHAR(64),                -- must differ from proposed_by
  UNIQUE (code, version)
);

CREATE TABLE txn.approval_step (
  id             UUID PRIMARY KEY,
  application_id UUID NOT NULL,
  level          SMALLINT NOT NULL,
  required_role  VARCHAR(30) NOT NULL,
  rule_codes     VARCHAR(200) NOT NULL,        -- why this step exists, e.g. 'CHECKER,HIGH_VALUE'
  status         VARCHAR(15) NOT NULL,         -- WAITING, PENDING, APPROVED, REJECTED, RETURNED
  decided_by     VARCHAR(64),
  decided_at     TIMESTAMPTZ,
  reason         TEXT,
  due_at         TIMESTAMPTZ,
  UNIQUE (application_id, level)
);
```

**API additions:** `GET /applications/{id}/approval-steps` (the chain with status and the reason for each step); `POST /applications/{id}/approve` acts on the current pending step and checks the role for that level; `GET /admin/approval-rules`, `POST /admin/approval-rules` (propose), `POST /admin/approval-rules/{id}/confirm` (second manager).

### 6.5 Parcel-level locking and concurrency \[DECISION\]

Two applications must never be able to change the same parcel in conflicting ways. The design uses three layers: a parcel claim when an application is submitted, a database lock during registration, and a final re-check of the register just before anything is written.

**1. Parcel claim at submission.** Submitting an application records which parcels and holdings it affects, and whether its claim is exclusive or shared:

```sql
CREATE TABLE txn.application_parcel (
  application_id  UUID NOT NULL,
  spatial_unit_id UUID NOT NULL,
  ba_unit_id      UUID,
  claim_type      VARCHAR(10) NOT NULL,   -- EXCLUSIVE, SHARED
  active          BOOLEAN NOT NULL DEFAULT true,
  claimed_at      TIMESTAMPTZ NOT NULL,
  released_at     TIMESTAMPTZ,
  PRIMARY KEY (application_id, spatial_unit_id)
);
-- at most one active exclusive claim per parcel, enforced by the database
CREATE UNIQUE INDEX ux_parcel_exclusive_claim
  ON txn.application_parcel (spatial_unit_id)
  WHERE active AND claim_type = 'EXCLUSIVE';
```

| Application type | Claim | Can run alongside |
| --- | --- | --- |
| Transfer, inheritance, subdivision / merger, correction of rights or geometry | EXCLUSIVE | Nothing else that changes the parcel |
| Mortgage registration or release, lease payment or renewal | SHARED | Other SHARED claims; blocked while an EXCLUSIVE claim is active |
| Court order | Overrides | Always accepted. Puts every other open application on the parcel ON\_HOLD, with an SMS to its applicant |

- A conflicting submission fails with `409 PARCEL_HAS_ACTIVE_APPLICATION`, naming the blocking application number so the front desk can explain.
- Claims are released when the application is REGISTERED, REJECTED, cancelled or expired, never by hand. A Registrar (the service's `REG_*_Approver`) may release a stale claim in exceptional cases. A reason is required, the Office Head is notified, and the action is audited.
- SHARED-versus-EXCLUSIVE checks run under a PostgreSQL transaction-level advisory lock on the parcel (`pg_advisory_xact_lock`), so two submissions arriving at the same moment are serialised.

**2. Lock during registration.** The step from APPROVED to REGISTERED runs in one database transaction that:

1. takes `pg_advisory_xact_lock` for every affected parcel, in ascending ID order to avoid deadlocks;
2. selects the affected `ba_unit`, `rrr` and `rrr_party` rows `FOR UPDATE`;
3. re-validates the register (step 3 below);
4. writes the new versions, closes the old ones, writes lineage and audit rows, and releases the claim, all before commit.

**3. Re-validation immediately before registration.** When the registrar verifies an application, the system stores a snapshot of the current holders, shares and restriction versions. At registration it checks the following:

- the current versions still equal the snapshot;
- no new blocking restriction (injunction, caveat, displacement protection) exists;
- the parcel is still REGISTERED and the holding ACTIVE;
- every approval step is still valid.

If anything changed, registration fails with `STALE_REGISTRY_STATE`. The application goes back to VERIFIED for re-checking, and the approvals are re-run.

**Optimistic locking** (`version` columns, `ETag` / `If-Match`) still protects ordinary record edits. The parcel claim and registration lock add protection at the level of whole transactions.

**Required tests:** two threads submitting transfers for the same parcel, where exactly one claim succeeds; two registrations racing, where exactly one commits; a court order during the approval chain, which puts the application ON\_HOLD; and a restriction added after verification, which is caught by re-validation.

### 6.6 Service catalogue and step library \[DECISION\]

Services are not coded one by one. Each service is a versioned catalogue entry assembled from a fixed library of coded, tested step types, and the engine generates its state machine from that entry. Administrators can add or adjust services without a release. A new kind of step, or a new legal effect, still needs code. The transfer workflow in Section 6.1 and the types in Section 6.2 are the seeded version-1 catalogue entries.

**Step library**

| Step type | What it does | Default responsible role (Annex B) | Configurable | Fixed in code |
| --- | --- | --- | --- | --- |
| `INTAKE` | Applicant identity, parties, parcel selection, documents | `FO_Intake_User` | Document checklist, extra form fields | Party identification, parcel must exist |
| `FEE_ASSESSMENT` | Calculates fees | `REV_Assessment_User` | Fee rule code | Calculation engine |
| `PAYMENT` | Verifies receipt references | `REV_Payment_Verifier` | Allowed payment channels | Verification and reversal rules; verifier is not the assessor |
| `VERIFICATION` | Maker prepares and verifies the case | The service's maker role, e.g. `REG_Transfer_User`, `REG_Mutation_User`, `DISP_Case_User`, `LEASE_Contract_User` | Verification checklist (chosen from coded checks) | Kebele scope; snapshot of holders and restrictions for re-validation |
| `PUBLIC_NOTICE` | Notice and objection period | System; objections recorded by the maker role | Period (setting), SMS on or off | Objection puts the case ON\_HOLD |
| `SURVEY` | Geometry work with its own maker–checker | `CAD_Survey_User` / `CAD_Field_Adjudicator`, approved by `CAD_Survey_Approver` | Allowed operations (split, merge, correct) | Topology, area and lineage checks |
| `PLAN_REVIEW` | Checks conformity with the approved structure or local development plan | `PLAN_Compliance_Reviewer` | Which services and land-use changes require it | Reviewer decision and reason are recorded |
| `APPROVAL_CHAIN` | Checker plus policy levels | Level 1: the service's `*_Approver` (e.g. `REG_Transfer_Approver`, `DISP_Hold_Approver`); higher levels: `REG_Senior_Approver` | Policy rule set (Section 6.4) | No self-approval; payment, legal-hold and consent gates |
| `REGISTRATION` | Writes the legal effect | System | Effect handler chosen from a coded list: `TRANSFER_RIGHTS`, `ADD_RESTRICTION`, `RELEASE_RESTRICTION`, `SPLIT_MERGE`, `CORRECT_RECORD`, `FIRST_REGISTRATION`, `RENEW_LEASE`, `PLACE_LEGAL_HOLD`, `LIFT_LEGAL_HOLD`, `VOID_ENTRY` | Locking and re-validation (Section 6.5), append-only versioning |
| `CERTIFICATE_ISSUE` | Prints a certificate or extract | `REG_Certificate_Issuer` | Template code | Released sheet serial (Section 8.6), QR code, revocation of the previous certificate |
| `CASE_RECORD` | Records and tracks a case with no register effect | `DISP_Grievance_User`, `FO_Status_Inquiry` | Case categories, deadlines | Cannot write to the register |
| `NOTIFY` | Sends messages | System | Template, recipients (applicant, holders, bank) | Queue and retries |

**Service definition**

```sql
CREATE TABLE txn.service_definition (
  id                     UUID PRIMARY KEY,
  code                   VARCHAR(30) NOT NULL,     -- TRANSFER, INHERITANCE, MORTGAGE_REG, ...
  version                INT NOT NULL,
  name_en VARCHAR(100) NOT NULL, name_ti VARCHAR(100) NOT NULL,
  claim_type             VARCHAR(10) NOT NULL,     -- EXCLUSIVE, SHARED, OVERRIDE (Section 6.5)
  steps                  JSONB NOT NULL,           -- ordered steps with their parameters
  document_checklist     JSONB NOT NULL,           -- [{docType, mandatory, condition}]
  form_extension_schema  JSONB,                    -- extra fields (JSON Schema subset)
  allowed_lifecycle_states VARCHAR(100) NOT NULL,  -- e.g. 'REGISTERED'
  status                 VARCHAR(25) NOT NULL,     -- DRAFT, PENDING_CONFIRMATION, ACTIVE, RETIRED
  effective_from         TIMESTAMPTZ NOT NULL,
  proposed_by            VARCHAR(64) NOT NULL,
  confirmed_by           VARCHAR(64),
  UNIQUE (code, version),
  CHECK (confirmed_by IS NULL OR confirmed_by <> proposed_by)
);
```

**Validation when a service is saved (the tier-3 guardrails)**

- **Shape.** A register service must start with `INTAKE` and include exactly one `REGISTRATION`; only `CERTIFICATE_ISSUE` and `NOTIFY` may follow it. A case-only service (such as the grievance log) uses `CASE_RECORD` instead, has no `REGISTRATION` step and can never change the register.
- **Required steps.** Every service whose effect changes rights, restrictions or geometry must have `VERIFICATION` and then `APPROVAL_CHAIN` before `REGISTRATION`. These steps cannot be removed.
- **Payment.** If the fee rule can produce a fee above zero, `PAYMENT` must come before `REGISTRATION`.
- **Compatibility.** The effect handler must be compatible with the claim type. `SPLIT_MERGE` requires a `SURVEY` step, and a `PLAN_REVIEW` step where the planning setting requires it.
- **Role checks.** Every step's role must exist and be active in the current Annex B version, and must have the right type: Maker roles for intake, verification and case steps, Checker roles for approvals, and the Print/Issue permission for certificates. The maker role and the level-1 approver role of a service must form a prohibited pair in the conflict rules, so that one person can never hold both.
- **Fixed transitions.** RETURNED, REJECTED and ON\_HOLD are added to every service automatically and cannot be removed.
- **Conditions.** Checklist conditions ("if married", "if heirs include a minor", "if bank is a party") are chosen from a coded list, not written as free text.

**Extra form fields.** `form_extension_schema` lets admins add fields a service needs, such as a bank branch for mortgages or an inheritance case number. Values are stored in `txn.application.extension` (JSONB) and rendered by a schema-driven form in the frontend (react-jsonschema-form). These fields are searchable but are never part of the legal register, and they cannot change legal effects.

**Versioning.** Each application is bound to the service-definition version in force when it was submitted. The version-1 entries (transfer, inheritance, subdivision/merger, mortgage registration and release, court order, correction, lease renewal) are seeded by Flyway and changed afterwards only through the catalogue screens.

## 7. API design

The REST API is versioned, documented with OpenAPI 3 (springdoc), and is the only way into the business logic. The frontend, reports and partner integrations all use it.

### 7.1 Conventions \[DECISION\]

- Base path `/api/v1`; JSON; resource nouns in plural; kebab-case paths; camelCase fields.
- Geometry in GeoJSON (RFC 7946, EPSG:4326) over the API; converted to EPSG:20137 for storage.
- Pagination: `?page=0&size=20&sort=field,asc`; responses carry `content`, `page`, `totalElements`.
- Errors: RFC 9457 Problem Details (`type`, `title`, `status`, `detail`, `errors[]`) with stable error codes such as `RRR_BLOCKING_RESTRICTION` and `MAKER_CHECKER_VIOLATION`.
- State changes go through command endpoints (`POST /applications/{id}/approve`), not generic `PATCH` of the status field.
- Optimistic locking: `ETag` / `If-Match` on every update.
- Idempotency: an `Idempotency-Key` header is required on submit and payment endpoints.
- Every request carries a correlation ID (`X-Request-Id`), logged and stored in the audit record.

### 7.2 Main endpoints

The Roles column below names staff groups for readability. Each endpoint is protected by a permission (business object × action), and Annex B decides which roles hold it (Section 8.1). All endpoints apply kebele or batch scope and personal-data masking.

| Method and path | Purpose | Roles |
| --- | --- | --- |
| `GET /parcels?bbox=&kebele=&q=` | Search parcels by map extent, kebele, parcel number or holder name | All staff |
| `GET /parcels/{id}` | Parcel with geometry, current holding, RRRs, history summary | All staff |
| `GET /parcels/{id}/history` | All versions of geometry and rights over time | Registrar, supervisor, auditor |
| `POST /parties` / `GET /parties?q=` | Register and search persons and organisations | Front desk, registrar |
| `POST /applications` | Create an application (type, parcel, parties, documents) | Front desk |
| `POST /applications/{id}/submit` | Submit; starts fee assessment | Front desk |
| `POST /applications/{id}/payments` | Record a payment receipt reference | Cashier |
| `POST /applications/{id}/verify` | Maker verification | Registrar |
| `POST /applications/{id}/objections` | Record an objection during public notice | Registrar |
| `POST /applications/{id}/approve` / `reject` / `return` | Decision at the current approval level (checker, then any policy levels); reject and return need a reason | Supervisor |
| `GET /applications?status=&overdue=true` | Work queues | Staff by role |
| `POST /documents` (multipart) | Upload a scan or photo; returns the document ID | Front desk, registrar, surveyor |
| `POST /certificates/{holdingNo}/issue` | Generate a certificate PDF | Registrar |
| `GET /public/verify/{code}` | **Public, no login:** check that a certificate or extract is genuine and current (returns limited fields only) | Anyone |
| `POST /adjudication/campaigns/{id}/imports` | Import a QField package or GeoPackage into staging | Surveyor |
| `POST /adjudication/claims/{id}/accept` | Promote a validated claim to first registration | Supervisor |
| `GET /fees/schedule` | Published fee schedule | Public |
| `GET /reports/kpis?from=&to=` | Service statistics | Manager, auditor |
| `GET /integration/extracts/{parcelId}` | Certified machine-readable extract for courts, banks and the region (API key + mTLS) | Integration clients |

## 8. Security, access control and audit

Security is designed around the corruption risks in the proposal. No single person can change a land record alone, every change is traceable, and any tampering with the record history can be detected.

### 8.1 Role model and segregation of duties \[DECISION\]

Access control follows the *Access Control & Segregation of Duties* design section and **Annex B: Role & Responsibility Matrix v1.0 (30 November 2026)**. This design fixes the principles and the rules the software must enforce. Annex B holds the full role catalog, permission ticks, conflict rules and job bundles as versioned data, loaded into the system. No single officer can create, approve and issue a land right alone.

**Principles** (requirements on the software, not only office policy)

1. **Least privilege:** each user gets only the roles their job needs, limited to their kebele(s), batch or unit where possible.
2. **Maker–checker:** every change to rights, boundaries, fees, valuations or allocations is prepared by one person and approved by another.
3. **No self-approval:** no one may approve a record they created or last edited, whatever roles they hold.
4. **Named accounts only:** no shared logins.
5. **Full audit trail:** every action records user, time, before and after values, and device.
6. **Time-limited access:** committee and migration roles expire automatically, and leavers are disabled on their last working day.
7. **Six-monthly review** of every active assignment.
8. **Data minimisation:** each role sees only the personal data it needs.

**Four layers**

| Layer | Defined in | Annex B v1.0 | Notes |
| --- | --- | --- | --- |
| Permission | Code | 8 actions per business object: View, Create/Edit, Submit, Approve/Reject, Void/Cancel, Print/Issue, Bulk Export, Configure (AC-01) | Endpoints check permissions, never role names |
| Role (`MODULE_Function_Type`) | Annex B, imported into `iam.role` | 59 roles in 12 modules | Type: Maker, Checker, Viewer, Special, Admin or External; each role also has a data scope, a personal-data level and a risk level |
| Job bundle | Annex B, imported into `iam.bundle` | 33 bundles, one per job title | Users normally get exactly one bundle. Any extra role needs separate approval and a conflict check |
| Assignment | Operational register `iam.assignment` | Filled in before go-live | Named user, bundle or role, scope, start and end date, requester, approver, next review. Not circulated with the proposal |

**Role catalog by module and version-1 status**

| Annex B module | Roles | LAS module(s) | Version 1 |
| --- | --- | --- | --- |
| Front Office (2) | `FO_Intake_User`, `FO_Status_Inquiry` | `transactions`, `references` | Active |
| Cadastre & Survey (5) | `CAD_Survey_User`, `CAD_Field_Adjudicator`, `CAD_Survey_Approver`, `CAD_Map_Viewer`, `CAD_Reference_Admin` | `cadastre`, `adjudication` | Active |
| Registry (14) | `REG_FirstReg_*`, `REG_Transfer_*`, `REG_Mutation_*`, `REG_Encumbrance_*`, `REG_Correction_*` (each `_User` and `_Approver`), `REG_Void`, `REG_Certificate_Issuer`, `REG_Certificate_Custodian`, `REG_Registry_Viewer` | `registry`, `transactions`, `certificates` | Active |
| Revenue & Payments (7) | `REV_Assessment_User`, `REV_Payment_Verifier`, `REV_Waiver_User`, `REV_Waiver_Approver`, `REV_Tariff_Admin`, `REV_Tariff_Approver`, `REV_Report` | `fees` | Active |
| Lease & Allocation (10) | `LEASE_Contract_User`, `LEASE_Contract_Approver`; `LEASE_LandBank_*`, `LEASE_Allocation_*`, `LEASE_Tender_Committee`, `LEASE_Valuation_*`, `LEASE_Compliance_User` | `fees`, later land-allocation and valuation modules | Contract roles active (lease renewal and amendment). The others are seeded but inactive until their module is switched on |
| Planning (1) | `PLAN_Compliance_Reviewer` | `transactions` (`PLAN_REVIEW` step) | Active |
| Disputes & Legal (3) | `DISP_Case_User`, `DISP_Hold_Approver`, `DISP_Grievance_User` | `registry` (legal holds), `transactions` (court orders, grievance log) | Active |
| Records & Migration (3) | `DOC_Scan_User`, `DOC_Migration_Verifier`, `DOC_Archive_Viewer` | `documents`, `migration` | Active; scan and verifier roles time-limited to the migration phase |
| Reports (3) | `RPT_Operational`, `RPT_Management`, `RPT_Data_Export` | `reporting` | Active |
| External & Public (4) | `PUB_Citizen`, `PUB_Public_Search`, `EXT_Bank_Viewer`, `EXT_Court_Viewer` | `references`, integration API | Bank and court roles active through the extract API; public search limited to QR verification; `PUB_Citizen` inactive until the citizen portal (version 2) |
| Oversight (3) | `AUD_Auditor_ReadOnly`, `AUD_AuditLog_Viewer`, `AUD_Ethics_Viewer` | `audit`, `reporting` | Active |
| System (4) | `SYS_User_Admin`, `SYS_Access_Approver`, `SYS_Config_Admin`, `SYS_Security_Admin` | `access`, `configuration` | Active |

**Roles proposed for Annex B v1.1 \[OPEN\].** Two duties in this design have no Annex B role yet:

- `REG_Senior_Approver` (Checker) gives the extra policy-level approvals of Section 6.4. Default bundle: Office Head, or a delegated deputy.
- `SYS_Config_Approver` (Checker) confirms configuration changes prepared by `SYS_Config_Admin` (Section 4.1). It must not be held by the ICT Officer.

Until v1.1 is approved, both duties fall to the Office Head.

**Earlier role names.** Drafts v0.1 to v0.7 used generic roles. Wherever older text still uses one, the Annex B role in this table applies.

| Earlier name | Annex B role(s) and bundle |
| --- | --- |
| FRONT\_DESK | `FO_Intake_User` (Front Desk Officer) |
| CASHIER | `REV_Assessment_User` (Revenue Officer) and `REV_Payment_Verifier` (Finance Officer), always two people |
| SURVEYOR | `CAD_Survey_User`, `CAD_Field_Adjudicator` (Surveyor); approval by `CAD_Survey_Approver` (Cadastre Team Leader) |
| REGISTRAR, acting as maker | the matching `REG_*_User` (Registration Officer) |
| SUPERVISOR, acting as checker | the matching `REG_*_Approver` (Registrar) |
| MANAGER, for policy-level approvals | `REG_Senior_Approver` (proposed) |
| MANAGER, for configuration | `SYS_Config_Approver` (proposed); `REV_Tariff_Approver` for fees |
| AUDITOR | `AUD_Auditor_ReadOnly`, `AUD_AuditLog_Viewer`, `AUD_Ethics_Viewer` |
| SYS\_ADMIN | `SYS_User_Admin`, `SYS_Config_Admin`, `SYS_Security_Admin`, always separate from access approval |
| INTEGRATION\_CLIENT | `EXT_Bank_Viewer`, `EXT_Court_Viewer`; non-human clients such as the queue system use technical service accounts with fixed scopes (Section 9.4) |

**Segregation of duties.** Annex B lists 31 role pairs: 28 prohibited and 3 conditional. They are imported into `iam.sod_rule` and checked whenever a role is assigned (AC-03), and the conditional ones are also checked at run time.

| Role A | Role B | Risk if one person holds both |
| --- | --- | --- |
| Any `REG_*_User` | The matching `REG_*_Approver` | Creates and approves own register entries |
| `CAD_Survey_User` / `CAD_Field_Adjudicator` | `CAD_Survey_Approver` or `REG_Mutation_Approver` | Draws or evidences a boundary and approves it, or the resulting subdivision |
| `REG_Transfer_Approver` | `REG_Certificate_Issuer` | Removes the last independent check before the title leaves |
| `REG_Certificate_Issuer` | `REG_Certificate_Custodian` | Can print unrecorded certificates |
| `REV_Assessment_User` | `REV_Payment_Verifier` | Sets the amount and confirms its payment |
| `REV_Payment_Verifier` | `REG_Transfer_Approver` | Removes the independent payment gate |
| `LEASE_Allocation_User` | `LEASE_Allocation_Approver` or `LEASE_Tender_Committee` | Sets tender terms and awards or scores bids |
| `DISP_Case_User` or `DISP_Hold_Approver` | `DISP_Hold_Approver` or `REG_Transfer_Approver` | Places or lifts a hold on own case, or lifts a hold and approves a transfer |
| `DOC_Scan_User` | `DOC_Migration_Verifier` | Migrates and accepts own legacy records |
| `REG_Void` | Any `REG_*_User` | Creates and then cancels register entries |
| `SYS_User_Admin` | `SYS_Access_Approver` or any REG, LEASE, REV or DISP role | Grants own access or transaction rights |
| `SYS_Config_Admin` | Any Checker role | Changes a workflow to skip approval, then approves |
| `SYS_Security_Admin` | Any land-record role | Key access combined with land data |
| Any `AUD_` role | Any Maker or Checker role | Auditors review their own work |

**Conditional pairs** (allowed only with the compensating control built into the system):

| # | Pair | Compensating control enforced by the LAS |
| --- | --- | --- |
| 29 | `FO_Intake_User` + any `REG_*_Approver` | The user can never approve a case they took in. A monthly report of every approval by such users goes to the Office Head for review |
| 30 | `REG_Transfer_User` + `REG_Encumbrance_Approver` | Approval is blocked on any parcel where the same user has an open transaction |
| 31 | `LEASE_Tender_Committee` + `LEASE_Allocation_Approver` | The approver may chair the committee, but the system refuses bid scores entered by the approver. Minutes are signed by all members |

**Example: transfer of holding** (at least five different people before a certificate leaves the office)

1. Front Desk Officer receives the application and verifies identity (`FO_Intake_User`).
2. Registration Officer prepares the transfer (`REG_Transfer_User`).
3. Revenue Officer assesses fees, and a Finance Officer confirms payment (`REV_Assessment_User`, `REV_Payment_Verifier`).
4. Registrar approves after the system confirms payment, no legal hold, and consent of all right holders (`REG_Transfer_Approver`). Extra policy levels follow if required (Section 6.4).
5. Certificate Officer prints the certificate on serial-numbered paper released by the Records Custodian (`REG_Certificate_Issuer`, `REG_Certificate_Custodian`).

**Data scope and personal-data levels**

- **Geographic and case scope (AC-04).**
  - Makers in Registry and Cadastre act only in their assigned kebele(s); Records & Migration makers only in their assigned batch.
  - Checkers act city-wide, so approvals are not tied to one locality.
  - External users see only consented (bank) or case-linked (court) parcels.
  - Enforcement is in two places. A shared scope filter adds the user's kebeles, batches or consents to every repository query, and every command re-checks the target parcel's kebele before it runs.
  - Kebele assignments of Registration Officers rotate. Assignments carry end dates, and a report lists officers in the same kebele longer than the `access.rotation.max_months` setting.
- **Personal-data levels (AC-05).**

| Level | What the user sees | Example roles |
| --- | --- | --- |
| Full | All details of right holders, including ID numbers and family members | Registrar, Legal Officer, Auditor |
| Masked | Name and parcel only; ID numbers and contact details hidden | Surveyor, Payment Verifier, Bank |
| Own | The citizen's own records only | Citizen portal (version 2) |
| None | No personal data; parcel and map data only | Map Viewer, Planner, System Admin |

DTO fields carry a `@PersonalData(level)` annotation, and one serializer blanks every field above the user's level. The highest level among the user's active roles for that parcel's scope applies. The same masking applies to PDFs, exports and search results. GeoServer layers and public search never contain personal data: public search shows only parcel ID, area, land use and whether the parcel is encumbered.

**Annex B version control.** Annex B is loaded through the signed configuration-package import (Section 4.1) and recorded in `iam.matrix_version`. The system shows which version is active, and this design is approved against v1.0. Changes to roles, permissions, conflict rules or bundles create a new Annex B version, approved by the Office Head (`SYS_Access_Approver`). Changes to the principles or the enforcement requirements (AC-01 to AC-13) need a revision of this design document. The role catalog and conflict rules are generic product seed data. Job titles, bundles and the User Assignment register belong to each town's deployment (Section 13.1).

### 8.2 Controls \[DECISION\]

- **No self-approval (AC-02):** enforced in the domain layer. An approver must differ from the user who created the record or application, from the user who last edited it, from the intake officer of the case, and from every earlier approver in the chain. Violations fail with `MAKER_CHECKER_VIOLATION`.
- **Payment and legal-hold gates (AC-06):** an approval step is refused while payment is unverified, a `LEGAL_HOLD` or `COURT_INJUNCTION` restriction is active on the parcel, or the consent of any right holder (including spouses) is missing. All three are checked again at registration (Section 6.5). Only `DISP_Hold_Approver` places or lifts a legal hold.
- **Void (AC-08):** only `REG_Void` may cancel a register entry. A written reason and a decision reference document are mandatory. A void is written as a new compensating version, never a delete. The system refuses a void by anyone who created or prepared the entry.
- **Authentication (AC-12, AC-13):**
  - Keycloak OIDC with short-lived access tokens (5 minutes) and refresh tokens; named accounts only.
  - TOTP two-factor sign-in is required for every user holding a Checker, Special or Admin role. The LAS sets a user attribute that Keycloak's conditional login flow reads.
  - Accounts lock after repeated failed sign-ins (`auth.lockout.attempts`, default 5).
  - Sessions end after inactivity (`auth.session.idle_minutes`, default 15).
  - Accounts unused for `auth.inactive.disable_days` (default 60) are disabled.
- **Encryption:** TLS 1.2+ on all traffic; PostgreSQL data volume on an encrypted disk (LUKS); off-site backups encrypted with age or GPG. Keys are held only by `SYS_Security_Admin`, who has no land-record access.
- **Personal data:** compliance with Proclamation 1321/2024 through the personal-data levels above. The public verification endpoint returns only parcel number, holder initials, status and issue date.
- **Secure development:** OWASP ASVS Level 2 as the baseline; dependency scanning (OWASP Dependency-Check or Trivy); no secrets in the repository (`.env` and Docker secrets).

### 8.3 Tamper-evident audit log

Every state change writes one row to `audit.event` in the same database transaction:

```text
audit.event(seq BIGSERIAL, occurred_at, actor_id, actor_roles, action, permission, entity_type, entity_id,
            before_json, after_json, reason, decision_ref, request_id, client_ip, device_id, user_agent,
            auth_session_id, prev_hash CHAR(64), hash CHAR(64))
hash = SHA-256(prev_hash || canonical_json(row without hash))
```

- The table is insert-only. The application's database role has no UPDATE or DELETE on it, and a trigger rejects them.
- A nightly job recomputes the chain. Any break raises `AuditChainBroken` and alerts the manager and auditor.
- Each day's last hash is printed on the daily register report and signed by the supervisor (paper anchor). Optionally it is also sent to the regional bureau, so history cannot be rewritten without detection. A blockchain anchor can be added later through the same interface.

### 8.4 System enforcement requirements (AC-01 to AC-13)

The software enforces these rules itself; office procedure alone is not enough.

| ID | Requirement | Where it is designed |
| --- | --- | --- |
| AC-01 | Role-based access with permissions per action: View, Create/Edit, Submit, Approve/Reject, Void, Print/Issue, Bulk Export, Configure | Section 8.1 (permission layer); `@RequiresPermission` on every endpoint |
| AC-02 | Block anyone from approving a record they created or last edited | Section 8.2; approval engine (Section 6.4) |
| AC-03 | Reject any role assignment that creates a prohibited pair; flag conditional pairs for approval | Section 8.5, assignment check against `iam.sod_rule` |
| AC-04 | Restrict Maker actions to assigned kebele(s) or batch | Section 8.1, scope filter |
| AC-05 | Mask personal data according to the role's personal-data level | Section 8.1, `@PersonalData` serializer |
| AC-06 | Prevent approval while a legal hold exists or payment is unverified | Sections 8.2 and 6.5 |
| AC-07 | Track every certificate serial number from receipt through printing, issue or spoilage | Section 8.6 |
| AC-08 | Require a written reason and decision reference for every Void | Section 8.2 |
| AC-09 | Append-only audit log with user, time, action, before/after values and device | Section 8.3 |
| AC-10 | Expire time-limited roles automatically on their end date | Section 8.5, nightly expiry job |
| AC-11 | Log each bulk export with purpose and approver | Section 8.6 |
| AC-12 | Two-factor sign-in for all Checker, Special and Admin roles | Section 8.2 |
| AC-13 | Lock accounts after repeated failed sign-ins and after inactivity | Section 8.2 |

### 8.5 Access lifecycle and governance (module `access`)

Access is requested by a line manager, approved by the Office Head and granted by the ICT Officer: three different people, enforced by the system.

1. **Request.** The line manager requests a job bundle (or an extra role) for a named employee, with scope (kebeles or batch) and start date, and optionally an end date.
2. **Approve.** `SYS_Access_Approver` sees an automatic conflict report against the SoD rules. A prohibited pair cannot be approved. A conditional pair needs the compensating control acknowledged.
3. **Grant.** `SYS_User_Admin` creates or enables the Keycloak account and activates the approved assignment. The system re-checks conflicts at this point, and the grantor can never be the requester or the approver.
4. **Record.** The assignment register keeps requester, approver, grantor, dates and the next review date. It is the operational User Assignment register of Annex B.
5. **Change.** A transfer to another job ends the old bundle before the new one starts. The two never overlap.
6. **Review.** Every six months a review campaign asks `SYS_Access_Approver` to re-confirm each active assignment. Unconfirmed assignments are suspended automatically.
7. **Revoke.** Leavers are disabled on their last working day. Accounts are kept, never deleted, so the audit trail stays intact.
8. **Expire (AC-10).** A nightly job ends assignments that reach their end date: tender committee roles after the award, and migration roles at the end of the migration phase.

The Internal Auditor reviews the audit log and the register at least quarterly. The Ethics & Anti-Corruption Officer has read-only access for investigations.

```sql
CREATE TABLE iam.matrix_version (version VARCHAR(10) PRIMARY KEY, effective_from TIMESTAMPTZ NOT NULL,
  approved_by VARCHAR(64) NOT NULL, source_doc_id UUID, status VARCHAR(15) NOT NULL);   -- Annex B versions
CREATE TABLE iam.role (code VARCHAR(40) PRIMARY KEY, module VARCHAR(30) NOT NULL, role_type VARCHAR(10) NOT NULL,
  default_scope VARCHAR(20) NOT NULL, personal_data_level VARCHAR(8) NOT NULL, risk VARCHAR(10) NOT NULL,
  description TEXT NOT NULL, active BOOLEAN NOT NULL, matrix_version VARCHAR(10) NOT NULL);
CREATE TABLE iam.role_permission (role_code VARCHAR(40), object VARCHAR(40), action VARCHAR(15),
  PRIMARY KEY (role_code, object, action));     -- the Permission Matrix ticks
CREATE TABLE iam.sod_rule (id INT PRIMARY KEY, role_a_pattern VARCHAR(60) NOT NULL, role_b_pattern VARCHAR(60) NOT NULL,
  rule VARCHAR(12) NOT NULL,                     -- PROHIBITED, CONDITIONAL
  control_code VARCHAR(40), risk TEXT NOT NULL);  -- control_code maps to a coded compensating control
CREATE TABLE iam.bundle (code VARCHAR(60) PRIMARY KEY, job_title_en TEXT NOT NULL, job_title_ti TEXT,
  default_scope VARCHAR(20) NOT NULL, notes TEXT);
CREATE TABLE iam.bundle_role (bundle_code VARCHAR(60), role_code VARCHAR(40), PRIMARY KEY (bundle_code, role_code));
CREATE TABLE iam.assignment (
  id UUID PRIMARY KEY, user_id VARCHAR(64) NOT NULL, employee_id VARCHAR(30),
  bundle_code VARCHAR(60), role_code VARCHAR(40),             -- one of the two
  scope_type VARCHAR(15) NOT NULL, scope_values TEXT[],      -- KEBELE, BATCH, CITY, CONSENT, CASE, TENDER
  valid_from DATE NOT NULL, valid_to DATE,
  status VARCHAR(12) NOT NULL,                               -- REQUESTED, ACTIVE, SUSPENDED, EXPIRED, REVOKED
  requested_by VARCHAR(64) NOT NULL, approved_by VARCHAR(64), granted_by VARCHAR(64),
  conditional_rule_ids INT[], control_acknowledged_by VARCHAR(64),
  next_review_at DATE NOT NULL,
  CHECK (approved_by <> requested_by AND granted_by <> approved_by AND granted_by <> requested_by)
);
CREATE TABLE iam.access_review (id UUID PRIMARY KEY, campaign VARCHAR(20) NOT NULL, assignment_id UUID NOT NULL,
  decision VARCHAR(12), decided_by VARCHAR(64), decided_at TIMESTAMPTZ);
```

At sign-in, the user's active assignments are expanded into permissions with their scopes and cached for the session. Keycloak authenticates and enforces MFA, while authorisation decisions are made by the LAS from the `iam` tables.

### 8.6 Certificate stock control and bulk exports

**Certificate stock (AC-07).** Blank certificate paper is serial-numbered and tracked sheet by sheet.

```sql
CREATE TABLE cert.paper_batch (id UUID PRIMARY KEY, received_at TIMESTAMPTZ NOT NULL, serial_from VARCHAR(20) NOT NULL,
  serial_to VARCHAR(20) NOT NULL, received_by VARCHAR(64) NOT NULL, delivery_doc_id UUID);
CREATE TABLE cert.paper_sheet (serial VARCHAR(20) PRIMARY KEY, batch_id UUID NOT NULL REFERENCES cert.paper_batch(id),
  status VARCHAR(10) NOT NULL,                   -- IN_STOCK, RELEASED, PRINTED, ISSUED, SPOILED, VOIDED
  released_to VARCHAR(64), released_by VARCHAR(64), released_at TIMESTAMPTZ,
  certificate_id UUID, spoiled_reason TEXT, CHECK (released_to IS NULL OR released_to <> released_by));
```

- `REG_Certificate_Custodian` receives stock and releases sheets to a named Certificate Officer.
- `REG_Certificate_Issuer` can print only on a sheet released to them, and only for an approved, fully paid transaction. The sheet serial is printed on the certificate and stored with it.
- A spoiled sheet must be recorded with a reason and physically returned.
- A monthly stock report (in stock, released, printed, issued, spoiled) supports the stock count witnessed by the Internal Auditor.

**Bulk exports (AC-11).** `RPT_Data_Export` can run only an approved export request. Each request records dataset, filters, purpose, requester and approver \[OPEN: approver role, default Office Head\]. Each run records row count and file checksum. Exports apply personal-data masking at the Masked level unless the approved purpose requires Full.

## 9. GIS, field sync and integrations

All external exchange goes through defined adapters: GeoServer for maps, a staging schema for field data, and ports with swappable implementations for SMS and outside registries. Nothing outside the application writes to the legal tables.

### 9.1 GeoServer

- Workspace `las`. Layers are published from read-only database views in schema `pub`: `pub.parcels_current` (geometry, parcel number, status, land use; no personal data), `pub.kebele_boundaries`, `pub.orthophoto` (GeoTIFF / COG mosaic).
- Services: WMS and WMTS (cached tiles via GeoWebCache) for the staff app; WFS read-only for the regional bureau and planning, behind authentication.
- Styles in SLD, kept in the repository under `infra/geoserver/styles` and applied by a provisioning script (GeoServer REST API) so the setup can be reproduced.

### 9.2 Field data collection (QField)

1. A surveyor prepares a QGIS project per adjudication block: orthophoto, existing parcels and a claim form (holder name, ID, phone, photos, witnesses, evidence type).
2. Tablets work offline. Packages sync through self-hosted QFieldCloud, or are exported as a GeoPackage when connectivity is poor \[OPEN\].
3. The import endpoint loads data into `adj.staging_*` tables only. Validation checks topology (gaps, overlaps, slivers), required attributes, duplicate persons and photo links.
4. Valid claims go on public display (printable maps and lists per block). After the display period, a supervisor accepts claims, which creates parties, spatial units and RRRs through the normal domain services.

### 9.3 External integrations (ports and adapters)

| Port (interface) | Version 1 adapter | Later |
| --- | --- | --- |
| `SmsGateway` | HTTP bulk SMS adapter (provider configurable); console adapter in dev | USSD status menu |
| `NationalParcelIdService` | Manual entry plus format validation | API to the national urban registry when available \[OPEN\] |
| `NationalIdLookup` | None; ID number stored as entered | Fayda national ID verification, if access is granted |
| `PaymentVerifier` | Manual receipt reference entry with cashier sign-off | Bank or mobile-money API callbacks |
| `RegistryExtractFeed` | Signed JSON extract API for courts and banks | Push feed to the regional bureau |
| `AuditAnchor` | Daily hash on a printed report | Regional server or blockchain anchor |

### 9.4 Application numbers, QR identification and queue integration

The LAS is the single source of reference numbers. Every application, document, receipt, notice and certificate gets a unique number and a QR code from one `references` module. An external queue management system (QMS) can request an application number the moment a citizen arrives. That number then follows the case: the applicant, every uploaded document, the payment and the resulting certificate are all linked to it.

**What carries a number and a QR code \[DECISION\]**

| Entity | Number format (example) | QR printed on | A public scan shows |
| --- | --- | --- | --- |
| Application (case) | `MCW-2026-TR-000123-45` (town code from the jurisdiction profile, year, service code, sequence, check digits; MCW is Maichew's code) | QMS ticket, application receipt, public notice | Service type, status, last update date; no names |
| Uploaded document | `DOC-2026-000456-12` | Stamp or label on the paper original; cover sheet of the scan batch | Nothing (staff only) |
| Legacy archive file | `FILE-03-001234-88` | Folder label, linking old paper files to parcels | Nothing (staff only) |
| Payment receipt | `RCP-2026-000789-31` | Receipt | Amount, date, valid or reversed |
| Public notice | `NTC-2026-000210-05` | Posted notice | Parcel number, notice end date, how to object |
| Certificate / certified extract | `CERT-2026-000055-63` | Certificate, extract | Valid or revoked, parcel number, holder initials, issue date |

- **Numbers are never reused.** Sequences are per type and year, gap-free where possible. Check digits use ISO 7064 MOD 97-10, so mistyped numbers are rejected. Unused or expired numbers stay recorded and are reported.
- **QR content.** The QR holds only a URL with an opaque, signed token: `{jurisdiction.publicBaseUrl}/q/{token}`. The token is the reference ID plus a truncated HMAC-SHA256, so it cannot be guessed or forged. No personal data is ever encoded in a QR code.
- **Two ways to scan.** Scanned in the staff app (USB 2D scanner or webcam), the token opens the full record for a logged-in user with the right role. Scanned by a phone, it opens the public verification page through `GET /public/verify/{token}`, showing only the fields in the table above.
- **QR images.** Generated on demand as SVG or PNG (ZXing), with the number printed in text under the code for manual entry.

**Queue management integration flow**

1. A citizen arrives. The QMS kiosk or receptionist selects the service (for example, transfer) and optionally records the name, phone and ID number.
2. The QMS calls `POST /api/v1/integration/applications/reservations`. The LAS returns the application number, QR token and URL, and an expiry time, with status RESERVED.
3. The QMS prints a ticket with its own queue number and the LAS application number and QR code.
4. At the counter, the front desk scans the QR. The LAS opens a draft application pre-filled with the service type and applicant details. The applicant is matched to an existing party or registered as new, and is linked as APPLICANT. The reference becomes ACTIVE.
5. Every document scanned or uploaded for the case gets its own document number and QR code, and is linked to the application. The payment receipt and, at the end, the certificate are linked the same way.
6. Each status change is pushed to the QMS by a signed webhook (sent through the event outbox, with retries), or the QMS can poll for it. This lets the QMS display and SMS the case status.
7. Reservations not used by the end of the next working day become EXPIRED. Citizens served without the QMS get their number from the same service, called internally by the staff app, so all cases share one numbering sequence.

**Integration API (QMS client)**

| Method and path | Purpose |
| --- | --- |
| `POST /api/v1/integration/applications/reservations` | Reserve an application number. Body: `serviceType`, `channel` (KIOSK, COUNTER, PHONE), `qmsTicketId`, optional `applicant` {name, phone, idNumber}. Requires an `Idempotency-Key` header. Returns `applicationNo`, `qrToken`, `qrUrl`, `qrImageUrl`, `status`, `expiresAt` |
| `GET /api/v1/integration/applications/{applicationNo}` | Current status, service type, current step and waiting role (no personal data beyond what the QMS sent) |
| `POST /api/v1/integration/applications/{applicationNo}/cancel` | Cancel an unused reservation (citizen left) |
| `GET /api/v1/references/{refNo}/qr.svg` or `qr.png` | QR image for printing |
| Webhook `POST {qmsCallbackUrl}` | `ApplicationStatusChanged` events, signed with an `X-LAS-Signature` HMAC header |

Staff-side endpoints: `GET /api/v1/references/resolve/{token}` (scan to open any record) and `GET /api/v1/references/{refNo}/links` (everything linked to a number).

**Security:** the QMS authenticates as a Keycloak client using the OAuth2 client-credentials grant, over mTLS. Its only scopes are `applications:reserve` and `applications:status`. Requests are rate-limited (default 60 per minute), and every call is written to the audit log.

**Tables** (module `references`, schema `ref`)

```sql
CREATE TABLE ref.reference (
  id           UUID PRIMARY KEY,
  ref_no       VARCHAR(40) UNIQUE NOT NULL,     -- MCW-2026-TR-000123-45
  ref_type     VARCHAR(20) NOT NULL,            -- APPLICATION, DOCUMENT, ARCHIVE_FILE, RECEIPT, NOTICE, CERTIFICATE
  qr_token     VARCHAR(64) UNIQUE NOT NULL,
  status       VARCHAR(15) NOT NULL,            -- RESERVED, ACTIVE, CLOSED, EXPIRED, REVOKED
  public_level VARCHAR(10) NOT NULL,            -- NONE, LIMITED
  entity_type  VARCHAR(30),                     -- owning entity once created
  entity_id    UUID,
  issued_by    VARCHAR(64) NOT NULL,            -- user or integration client
  external_ref VARCHAR(64),                     -- e.g. QMS ticket id
  issued_at    TIMESTAMPTZ NOT NULL,
  expires_at   TIMESTAMPTZ
);

CREATE TABLE ref.reference_link (
  id           UUID PRIMARY KEY,
  reference_id UUID NOT NULL REFERENCES ref.reference(id),
  linked_type  VARCHAR(20) NOT NULL,            -- PARTY, APPLICATION, DOCUMENT, PAYMENT, CERTIFICATE, PARCEL
  linked_id    UUID NOT NULL,
  link_role    VARCHAR(20) NOT NULL,            -- APPLICANT, ATTACHMENT, SUBJECT_PARCEL, RECEIPT, OUTPUT
  valid_from   TIMESTAMPTZ NOT NULL,
  valid_to     TIMESTAMPTZ,                     -- links are closed, never deleted
  linked_by    VARCHAR(64) NOT NULL
);
CREATE INDEX ON ref.reference_link (linked_type, linked_id);
```

&#91;OPEN\] Which QMS product the town will use; whether it supports webhooks or only polling; the service codes to use on tickets.

### 9.5 Legacy record migration (module `migration`)

Existing paper certificates, lease agreements, maps, survey plans, court decisions, allocation documents, Excel sheets and any older databases cannot simply be uploaded and declared official. They pass through a controlled pipeline. Only validated, reconciled and approved records reach the official register, and each one keeps its full provenance.

**Pipeline**

1. **Inventory.** Register every legacy source (register book, folder, spreadsheet, database) as a migration source, with an archive file number and QR label (`FILE-...`, Section 9.4).
2. **Digitise and classify.** Scan the documents into SeaweedFS and classify each one (certificate, lease, survey plan, court decision, allocation letter).
3. **Extract.** Key in or import parcel and holder data into the staging schema `mig` (spreadsheet templates, CSV, or database extracts). Each staged record points to its source documents.
4. **Import spatial data.** Load digitised maps or CAD/GIS files into staging geometries, marked with accuracy class LEGACY\_DIGITISED.
5. **Detect duplicates and conflicts.** Automatic rules flag duplicate parcel numbers, the same parcel with different holders, the same person with different spellings or IDs, overlapping geometries, and areas that disagree with documents.
6. **Validate geometry.** Run the same topology checks as adjudication: gaps, overlaps, slivers and duplicates.
7. **Reconcile.** A registrar compares documents with staged records and resolves each conflict with a recorded decision and reason.
8. **Field verification** where needed. The record is sent to an adjudication block (Section 9.2) for on-the-ground checking with holders and neighbours.
9. **Approve.** Promotion to the official register needs two people: the Registration Officer who prepared the registry record (`REG_FirstReg_User`) and a Registrar (`REG_FirstReg_Approver`). High-risk cases (government land, conflicting claims) follow the approval policy in Section 6.4.
10. **Promote.** Approved records are written to the register through the normal domain services: parties, spatial units, holdings and rights, with lineage type MIGRATION\_RECONCILIATION where parcels were merged or split. Legacy parcel numbers are kept in `legacy_parcel_nos`.

**Record status:** IMPORTED → VALIDATED → CONFLICT → RECONCILED → FIELD\_VERIFICATION (optional) → APPROVED → PROMOTED, or REJECTED with a reason.

**Provenance kept for every migrated record**

```sql
CREATE TABLE mig.batch (
  id UUID PRIMARY KEY, batch_no VARCHAR(30) UNIQUE NOT NULL, source_type VARCHAR(30) NOT NULL,
  kebele_code VARCHAR(10), imported_by VARCHAR(64) NOT NULL, imported_at TIMESTAMPTZ NOT NULL,
  record_count INT, status VARCHAR(20) NOT NULL
);

CREATE TABLE mig.record_provenance (
  id                  UUID PRIMARY KEY,
  batch_id            UUID NOT NULL REFERENCES mig.batch(id),
  staged_record_id    UUID NOT NULL,
  source_document_ids UUID[] NOT NULL,       -- scanned originals
  legacy_reference    VARCHAR(60),           -- old register / file number
  verification_status VARCHAR(20) NOT NULL,  -- see record status above
  conflicts           JSONB,                 -- detected issues and how each was resolved
  field_verified      BOOLEAN NOT NULL DEFAULT false,
  reconciled_by       VARCHAR(64), approved_by VARCHAR(64), approved_at TIMESTAMPTZ,
  promoted_entity_type VARCHAR(30), promoted_entity_id UUID,  -- the official record created
  CHECK (approved_by IS NULL OR approved_by <> reconciled_by)
);
```

- Promoted registry records reference an LADM source of type LEGACY\_RECORD, which points back to the provenance row. The parcel dossier (Section 5.5) can therefore always show where a migrated record came from and who approved it.
- **Shared pipeline:** migration and adjudication use the same staging, validation and promotion services. Migration starts from documents; adjudication starts from the field.
- **API:** `POST /api/v1/migration/batches` (create and upload), `GET /api/v1/migration/batches/{id}/report` (counts by status, conflict list), `POST /api/v1/migration/records/{id}/reconcile`, `/send-to-field`, `/approve`, `/promote`, `/reject`.
- **Reconciliation dashboard:** progress by kebele and batch, open conflicts by type, and records waiting for approval.
- **Roles:** `DOC_Scan_User` scans, indexes and extracts within an assigned batch; `DOC_Migration_Verifier` compares migrated records with the paper originals and accepts or returns them (never the same person, SoD rule 22); `REG_FirstReg_User` reconciles conflicts and prepares the registry record; `CAD_Field_Adjudicator` does field verification; `REG_FirstReg_Approver` approves promotion; `AUD_Auditor_ReadOnly` reads all provenance. Scan and verifier roles expire at the end of the migration phase.

## 10. Frontend design

The staff app is one React SPA with role-based navigation. It is designed for desktop counters with slow, unreliable connections: light pages, cached base maps and clear error recovery.

**Main screens**

| Screen | Users | Key elements |
| --- | --- | --- |
| Login (Keycloak) | All | Tigrinya / English |
| My work queue | All staff | Applications by status; overdue badge; search by number or scan any QR (USB 2D scanner or webcam) |
| Parcel explorer | All staff | OpenLayers map (orthophoto + parcels from WMTS); search; parcel panel with holding, RRRs, documents, history timeline |
| New application wizard | Front desk | Type, parcel, parties (search or create), documents, review, submit; prints a receipt with tracking number |
| Application detail | Registrar, supervisor | State timeline, checks with pass/fail, documents viewer, actions allowed for the user's role only |
| Geometry editor | Surveyor | Split, merge and edit with snapping; live topology warnings |
| Adjudication campaign | Surveyor, supervisor | Import, validation results, display lists and maps, objections, accept claims |
| Payments | Cashier | Assessed fees, record receipt, daily cash report |
| Certificates | Registrar | Preview, issue, reprint (logged), revoke |
| Dashboard | Manager, auditor | KPIs from Section 12 of the proposal; overdue list; audit integrity status |
| Admin | Sys admin | Users (links to Keycloak); settings browser with history and comparison; approval inbox for configuration changes; service catalogue builder (step library, checklists, extra fields); fee rules; approval rules; templates with preview; module and service switches; role–permission matrix; reference lists; holidays; configuration package export and import |

**Frontend standards:** feature-based folder structure; generated TypeScript API client from the OpenAPI spec (openapi-typescript or Orval); all strings in i18n files; Ethiopian calendar date picker; WCAG 2.1 AA for contrast and keyboard use; print stylesheets for receipts and display lists.

## 11. Non-functional requirements

| Area | Requirement |
| --- | --- |
| Scale | 20,000 parcels, 50,000 parties, 200,000 RRR versions, 2 million audit rows, 1 TB documents over 10 years without redesign |
| Users | 40 named staff, 25 concurrent |
| Performance | Parcel search under 1 s; parcel detail under 1.5 s; map tile under 300 ms from cache, on the local network |
| Availability | 98% during office hours; services continue during internet outages (everything runs locally) |
| Power resilience | Clean shutdown on UPS low battery; no data loss on power cut (PostgreSQL WAL, synchronous commit on) |
| Recovery | RPO 15 minutes (WAL archiving); RTO 4 hours from off-site backup onto replacement hardware |
| Data integrity | Zero silent changes: 100% of legal-record changes have an audit event and a source document |
| Localisation | Tigrinya and English UI; Ethiopian calendar; Ethiopic fonts in PDFs |
| Interoperability | LADM-conformant export (GeoPackage or INTERLIS / LADM-based JSON); OGC WMS / WFS; OpenAPI 3 |
| Maintainability | 80% line coverage on domain modules; Modulith boundary tests in CI; architecture decision records for every change |
| Security | OWASP ASVS L2; annual external security review; quarterly access review |

## 12. Deployment, operations and backup

Production is one on-premise server running Docker Compose, with a second machine (or the regional data centre) as the off-site backup target. Development and test use the same Compose file, so environments do not drift.

### 12.1 Containers

| Service | Image | Notes |
| --- | --- | --- |
| `nginx` | nginx:stable | TLS, serves the React build, reverse proxy to `api`, `geoserver`, `keycloak` |
| `api` | Built from `backend/` (Eclipse Temurin 21 JRE) | Spring Boot; health at `/actuator/health` |
| `db` | postgis/postgis:16-3.4 | Data volume on encrypted disk; WAL archiving to the backup volume |
| `geoserver` | Official GeoServer image | Read-only DB role; data directory under version-controlled provisioning |
| `keycloak` | quay.io/keycloak/keycloak | Own database schema; realm exported to `infra/keycloak/realm.json` |
| `minio` | minio/minio | Buckets: `documents`, `certificates`, `imports` |
| `qfieldcloud` | Optional | Only if self-hosted sync is chosen \[OPEN\] |
| `otel-collector`, `victoriametrics`, `victorialogs`, `victoriatraces`, `vmalert`, `grafana` | Official images | Observability stack (Section 12.5); single-node versions, data on the HDD volume |
| `backup` | pgBackRest + rclone (custom image) | Scheduled backups and off-site copy |

### 12.2 Recommended server (minimum)

8 CPU cores, 32 GB RAM, 2 × 1 TB SSD in RAID 1 for system and database, 4 TB HDD for documents and local backups, UPS with at least 30 minutes runtime plus solar charging, and a gigabit LAN switch. \[OPEN: confirm against the procurement budget.\]

### 12.3 Backup and recovery

- **Database:** pgBackRest full backup weekly, differential daily, continuous WAL archiving. Retention: 4 weekly, 12 monthly.
- **Documents:** SeaweedFS bucket replication or nightly rclone sync.
- **Off-site:** encrypted nightly copy to a second site (regional bureau or a cloud bucket) whenever a link is available. The copy resumes automatically after outages.
- **Restore test:** a full restore to a spare machine every quarter, recorded in the operations log.

### 12.4 Environments and release

`dev` (developer laptops, Compose), `test` (shared server, anonymised data), `prod` (land office). Releases are tagged images from CI. Flyway migrations run on start-up. Database changes must be backward compatible for one release, and every release has a rollback plan.

### 12.5 Observability (OpenTelemetry + VictoriaMetrics stack)

All telemetry uses OpenTelemetry (OTLP) and goes through one OpenTelemetry Collector, which routes metrics, logs and traces to the VictoriaMetrics stack. Grafana is the single place to view them.

```text
API (OTel Java agent) ──┐
SPA (OTel browser SDK) ─┤── OTLP ──> otel-collector ─┬─> VictoriaMetrics :8428  (metrics)
nginx, PostgreSQL,     │                            ├─> VictoriaLogs    :9428  (logs)
host (collector        ┘                            └─> VictoriaTraces  :10428 (traces)
receivers)                                vmalert ──> alerts (SMS / email to IT)
                                          Grafana ──> dashboards (all three sources)
```

- **Instrumentation \[DECISION\]:** the OpenTelemetry Java agent provides HTTP, JDBC and Spring tracing without code changes. Business metrics are added with the OTel API. Log records are JSON, carry `trace_id` and `request_id`, and are exported through OTLP. Personal data must never appear in logs or span attributes.
- **Collector receivers:** OTLP (API, SPA), `hostmetrics` (CPU, disk, memory), `postgresql`, `nginx` and `filelog` for container logs. Processors: `batch`, `memory_limiter`, and an `attributes` processor that strips personal data.
- **Business metrics:** applications by state, overdue applications, average processing time per service, SMS queue depth and failures, audit-chain verification result, backup age and size.
- **Alert rules (vmalert):** API down for more than 2 minutes; disk over 80%; last successful backup older than 26 hours; `AuditChainBroken`; SMS failure rate over 20%; UPS on battery (via host metrics or NUT).
- **Retention:** metrics 13 months; logs 90 days; traces 14 days (configurable, sized for the 4 TB HDD).
- **Grafana dashboards** provisioned from `infra/observability/grafana/`: Operations (host, containers, database), Application (latency, errors, traces), Service delivery (business KPIs, also read by the reporting module).

## 13. Repository structure, coding standards and testing

One mono-repository holds the backend, frontend, infrastructure and documentation, so Claude Code can see the whole system and keep it consistent.

```text
las-platform/                     # generic product repository: no town names inside
├── CLAUDE.md                     # points to docs/ and the rules below
├── docs/
│   ├── system-design.md          # this document
│   └── adr/                      # architecture decision records (0001-*.md)
├── backend/
│   ├── pom.xml                   # groupId org.las, artifactId las-backend
│   └── src/main/java/org/las/
│       ├── LasApplication.java
│       ├── shared/
│       ├── party/       { api/, domain/, application/, infrastructure/, web/ }
│       ├── cadastre/ registry/ transactions/ adjudication/ migration/
│       ├── fees/ documents/ certificates/ notifications/ audit/ reporting/
│       └── references/ configuration/
│   └── src/main/resources/
│       ├── db/migration/{module}/V{n}__*.sql   # schema only
│       └── db/seed/common/                      # generic seeds: setting definitions, step library, permissions
├── frontend/                     # package name las-web
│   └── src/{app, features/{parcels, applications, adjudication, migration, payments, certificates, dashboard, admin}, shared, i18n}
├── infra/
│   ├── docker-compose.yml, docker-compose.dev.yml   # project name las, containers las-*
│   └── nginx/ keycloak/ geoserver/ backup/ observability/
├── deployments/                  # one folder per town (or a separate config repository)
│   └── maichew/
│       ├── jurisdiction.yaml     # jurisdiction profile (Section 13.1)
│       ├── config-package/       # kebeles, fee rules, approval rules, services, templates, logos
│       └── .env.example          # LAS_* environment variables for this site
└── .github/workflows/ci.yml      # includes the town-name guard check
```

**Coding rules for Claude Code \[DECISION\]**

1. Respect module boundaries. Other modules may use only a module's `api` package. Run `ApplicationModules.of(LasApplication.class).verify()` in tests.
2. Domain classes have no Spring Web or JPA-specific logic beyond mapping annotations. Business rules live in domain services and entities, not controllers.
3. Never update or delete legal records. Use the versioning helper in `shared` that closes the old version and inserts the new one.
4. Every state-changing service method must write an audit event and must be covered by a test that asserts it.
5. Write a Flyway migration for every schema change; never change an applied migration.
6. Return DTOs (Java records) from controllers, mapped with MapStruct; never return entities.
7. Validate input with Bean Validation and handle errors as Problem Details in one global handler.
8. Put all user-facing text in i18n bundles (backend messages and frontend), in English and Tigrinya.
9. Format with Spotless (Google Java Format) and Prettier; CI fails on lint errors.
10. Record significant design choices as an ADR in `docs/adr/`.

11) Never hard-code a business value (fee, deadline, threshold, period, document list, message text, number format). Read it from the `configuration` module through a typed accessor, and declare its `setting_definition` in a Flyway seed. Tier-3 integrity rules (Section 4.1) are the opposite: they are never settings.
12) Workflow behaviour belongs in step types and effect handlers (Section 6.6), never in `if (serviceCode == ...)` branches.

13. Use generic names everywhere in code and infrastructure: packages, classes, database names and schemas, Keycloak realm and clients, GeoServer workspace, containers, environment variables, i18n keys and test data. Never use a town's name or code. Town-specific values come only from the jurisdiction profile and the town's configuration package (Section 13.1).

14) Protect every endpoint and command with a permission constant (`@RequiresPermission(object, action)`), never a role name. Apply the shared scope filter and the `@PersonalData` masking to every query, export and generated document, and route every approval through the approval engine, so the no-self-approval and gate checks cannot be bypassed.

**Testing strategy**

| Level | Tools | What it covers |
| --- | --- | --- |
| Unit | JUnit 5, AssertJ | Domain rules: state machine guards, maker–checker, share arithmetic, fee calculation |
| Module | Spring Modulith `@ApplicationModuleTest`, Testcontainers (PostGIS) | Each module in isolation, with its events |
| Architecture | Modulith verify, ArchUnit | Layer and boundary rules |
| API | Spring MockMvc / RestAssured; OpenAPI contract check | Endpoints, security per role, error codes |
| Spatial | Testcontainers PostGIS with fixture parcels | Overlap, split and merge topology |
| Frontend | Vitest + Testing Library | Components and forms |
| End to end | Playwright against Compose | Full transfer from application to certificate; public verification |
| Audit integrity | Dedicated test | Chain breaks are detected after a manual row change |

### 13.1 Generic naming and multi-town deployment \[DECISION\]

The code base is a reusable product. Each town is a deployment with its own jurisdiction profile, configuration package and environment file. Rolling the LAS out to another town is therefore an installation and configuration job, not a code change.

**Naming conventions**

| Item | Generic name (all towns) | Town-specific value comes from |
| --- | --- | --- |
| Java base package | `org.las.<module>` \[OPEN: final organisation domain, which must not contain a town name\] | — |
| Maven coordinates | `org.las:las-backend` | — |
| Repository | `las-platform` | `deployments/<town>/` or a separate configuration repository |
| Docker Compose project and containers | `las`, `las-api`, `las-db`, `las-geoserver`, ... | `.env` per site |
| PostgreSQL database and schemas | database `las`; schemas `party`, `cadastre`, `registry`, ... | — |
| Keycloak realm and clients | realm `las`; clients `las-web`, `las-api`, `las-qms` | Users and role assignments per site |
| GeoServer workspace and layers | `las`; `pub.parcels_current`, ... | Styles may be overridden in the configuration package |
| SeaweedFS buckets | `las-documents`, `las-certificates`, `las-imports` | — |
| Frontend package | `las-web` | Logo, town name and colours from the jurisdiction profile |
| Environment variables | `LAS_*` (for example `LAS_DB_URL`, `LAS_PUBLIC_BASE_URL`) | `.env` per site |
| i18n keys | `las.*`; no town names in message texts | Town names inserted from the profile |
| Reference numbers and parcel numbers | Patterns with a `{TOWN}` placeholder | `jurisdiction.code` (MCW for Maichew) |

**Jurisdiction profile.** A group of settings in the configuration module (category `JURISDICTION`), loaded at installation from `jurisdiction.yaml`. Changes need two people, like any other setting.

```yaml
jurisdiction:
  code: MCW                       # used in reference and parcel numbers
  name: { en: Maichew, ti: "ማይጫው" }
  region: Tigray
  zone: Southern
  publicBaseUrl: https://las.example.gov.et   # QR codes and public verification links
  crs: EPSG:20137                 # [OPEN] confirm with EGII
  timezone: Africa/Addis_Ababa
  defaultCalendar: ETHIOPIAN
  languages: [ti, en]
  currency: ETB
  logoAsset: logo.svg
  contact: { phone: "...", address: "..." }
```

Certificate, notice and SMS templates refer to `{{jurisdiction.name}}`, `{{jurisdiction.logo}}` and similar values, never to fixed town text. Kebeles and other administrative units are reference data in the town's configuration package.

**Seed data separation**

- `db/seed/common` (in the product): setting definitions, the step library, permissions, the Annex B role catalog and segregation-of-duties rules (Section 8.1), and the generic version-1 service catalogue.
- `deployments/<town>/config-package` (per town): kebeles, job bundles mapped to local job titles, fee rules, approval thresholds, service adjustments, templates, logo and GeoServer style overrides. It is imported through the signed configuration-package import (Section 4.1).

**Deployment model.** Version 1 uses one installation per town (single-tenant). This keeps each town's data on its own server, lets it keep working offline, and keeps operations simple. Reference numbers and parcel numbers include the jurisdiction code, and national parcel IDs are used where available. Records from several towns can therefore be combined later, for example in a regional reporting database or a future multi-town hosting model, without number clashes.

**Town-name guard in CI.** A build check fails if any configured town name or code (starting with `maichew` and `MCW`) appears anywhere outside `deployments/` and `docs/`. The check covers source code, SQL, seeds, tests, i18n files and infrastructure files.

## 14. Build plan for Claude Code

Build in ten milestones. Each milestone ends with working, tested software and is a natural prompt for one Claude Code session: "Implement milestone M*n* from `docs/system-design.md`; all acceptance criteria must pass." M1–M7 deliver what the pilot needs (Phase 1 of the proposal); M8–M10 complete version 1.

| # | Milestone | Scope | Acceptance criteria |
| --- | --- | --- | --- |
| M1 | Skeleton and infrastructure | Maven project (Spring Boot parent POM, Maven Wrapper) with empty Modulith modules; React + Vite app; Docker Compose with nginx, api, db, keycloak, minio, geoserver, all under generic las-\* names; jurisdiction profile loaded from deployments/maichew; CI pipeline with the town-name guard | `docker compose up` starts all services; login through Keycloak reaches a blank dashboard; Modulith verify passes in CI |
| M2 | Shared kernel and audit | Configuration module (settings register with versioning and two-person confirmation, module and service switches; Section 4.1); access module with Annex B v1.0 import, scoped and time-limited assignments, request–approve–grant flow, conflict checks and MFA attribute (Section 8); versioning helper, `ParcelId`, `Money`, Ethiopian date conversion, Problem Details handler; hash-chained `audit.event` with insert-only enforcement and nightly verification job | A setting change takes effect only after a different admin confirms it; a disabled module returns FEATURE\_DISABLED; assigning a prohibited role pair is refused and a conditional pair is flagged; an expired assignment stops working the next day; a Checker role cannot sign in without two-factor; tests prove that update/delete on audit fails and that a tampered row is detected |
| M3 | Party and documents | Party CRUD (versioned), search, group parties; document upload to SeaweedFS with checksum; `references` module with document numbers, QR tokens and printable labels; LADM source records | API and UI create and find parties; ID numbers and contacts are masked for Masked-level roles; a maker sees only parcels in their kebeles; uploaded file retrievable; SHA-256 stored |
| M4 | Cadastre and map | Spatial units with PostGIS, topology checks, history; separate status dimensions (Section 5.4); parcel lineage, lineage API and parcel dossier (Section 5.5); GeoServer provisioning of `pub` views; parcel explorer screen with OpenLayers | Overlapping parcel is rejected; a subdivision retires the parent, creates children with new IDs and lineage rows, and the area check passes; the dossier shows previous boundaries; map shows parcels over orthophoto; parcel panel loads in under 1.5 s on 20,000 test parcels |
| M5 | Registry (RRR) | BA units, rights, restrictions, responsibilities, shares, holder roles; holding↔parcel link table and time-versioned holder links with exclusion constraints (Section 5.2); parcel history timeline | Shares must sum to 1; a partial share transfer keeps the outgoing holder's link in history; one holding can cover two parcels; joint spousal default enforced; history shows all versions |
| M6 | Transactions and transfer workflow | Service catalogue, step library and state-machine generator (Section 6.6), with Transfer seeded as in Section 6.1; configuration snapshot at submission; work queues; maker–checker; multi-level approval policy engine and rule admin (Section 6.4); application-number reservation API, QMS webhook and scan-to-open at the counter (Section 9.4); public notice; objections; service-time limits and overdue job | Full transfer passes end to end; a new service assembled from library steps runs without code changes; saving a rights-changing service without verification or an approval chain is refused; changing the notice period does not affect applications already submitted; a user who took in, prepared or last edited a case cannot approve it; approval is refused while payment is unverified or a legal hold exists; objection puts the case ON\_HOLD; a second transfer on a parcel with an active exclusive claim is refused; of two racing registrations exactly one commits; a restriction added after verification fails registration with STALE\_REGISTRY\_STATE; a sale above the HIGH\_VALUE threshold needs a manager's approval after the supervisor's; a rule change takes effect only after a second manager confirms; a QMS-reserved number scanned at the counter opens a pre-filled draft, and the applicant, documents and receipt are all linked to it; overdue flagged |
| M7 | Fees, payments and certificates | Fee schedule, assessment, receipt reference; admin-editable, versioned certificate, receipt and notice templates with preview and two-person confirmation (Section 4.1); certificate PDF in Tigrinya/English with QR; public verification endpoint; revocation | Paid transfer issues a certificate on a serial-numbered sheet released by the custodian; printing on an unreleased sheet is refused; the monthly stock report balances; QR check shows valid; old certificate shows revoked |
| M8 | Adjudication, legacy migration and QField import | Campaigns; legacy migration batches with duplicate and conflict detection, reconciliation, two-person approval and provenance (Section 9.5); GeoPackage/QField import to staging; validation report; display lists and maps; accept claims into the registry | Sample QField package and a legacy Excel register import; duplicate parcel numbers and conflicting holders are flagged; a promoted record keeps its batch, source documents and two approvers; invalid geometries reported; accepted claim creates party, parcel and right |
| M9 | Notifications and other application types | SMS port, adapters, queue and retries; inheritance, subdivision/merger, mortgage, court order and correction configured as catalogue services (new step types or effect handlers only where the library lacks one); void by REG\_Void with a decision reference; legal holds by DISP\_Hold\_Approver; grievance log as a case-only service | SMS queued on submit and on notice; each type passes its own test path |
| M10 | Reporting, integration and hardening | KPI dashboard; approved and logged bulk exports; six-monthly access review campaign; monthly conditional-pair and kebele-rotation reports; extract API with API key + mTLS; LADM export; backups with pgBackRest; monitoring; security scan; Playwright suite | Restore test succeeds; dashboard shows the KPIs in Section 12 of the project proposal; no high-severity findings in scans |

**Suggested `CLAUDE.md` starter**

```markdown
# LAS Platform
Read docs/system-design.md before any change. It is the source of truth.
- Stack: Java 21, Spring Boot 3, Spring Modulith, Maven (wrapper ./mvnw); React 18 + TypeScript + Vite;
  PostgreSQL 16 + PostGIS; GeoServer; Keycloak; SeaweedFS; Docker Compose.
- Generic naming only: base package org.las, realm las, prefix LAS_. Never put a town name or code in code,
  schemas, seeds or tests; town values come from the jurisdiction profile (Section 13.1).
- Follow the coding rules in Section 13 and the module boundaries in Section 4.
- Never update or delete legal records or audit rows; use the versioning helper.
- Every state change: audit event + test. Every schema change: new Flyway migration.
- Work milestone by milestone (Section 14); finish acceptance criteria and tests first.
- Run: ./mvnw verify (backend), npm run lint && npm test (frontend), docker compose up (full stack).
```

## 15. Open questions and assumptions

These items do not block milestones M1–M5, but each must be settled before the milestone that depends on it.

| # | Question | Needed by | Who answers |
| --- | --- | --- | --- |
| 1 | Format and issuing process of the national parcel ID under Proclamation 1381/2017 E.C.; is there an API? | M4 | Ministry of Urban and Infrastructure / regional bureau |
| 2 | Official coordinate reference system for Tigray cadastral work (Adindan UTM 37N or a newer national frame) | M4 | EGII / regional bureau |
| 3 | RESOLVED (2 Dec 2026): build the full LAS rather than integrate with or extend the national software. The LAS still issues and stores the national parcel ID required by Proclamation 1381/2017 E.C., and exchanges data with national systems through the NationalParcelIdService and RegistryExtractFeed adapters. | Before M1 if possible | Ministry / regional bureau |
| 4 | Current fee schedule, lease rates and property-tax rules applied in Maichew | M7 | Town finance and land offices |
| 5 | Certificate layout and legal wording required by regional regulations | M7 | Regional bureau, legal office |
| 6 | Public notice period and objection rules (15 days assumed) | M6 | Legal review |
| 7 | QField sync: self-hosted QFieldCloud or file-based GeoPackage exchange | M8 | PIU, depending on connectivity |
| 8 | SMS provider and sender ID | M9 | Town administration |
| 9 | Do courts accept certified digital extracts as evidence? What format? | M10 | Woreda / zone court, legal review |
| 10 | Is kebele-level data scoping of staff access required? | M6 | Land office management |

**Access-control open items (Annex B v1.0)**

- Confirm the job titles and bundles against the actual Maichew land office structure, and record them in the deployment's Annex B version.
- Approve the two roles proposed for Annex B v1.1 (`REG_Senior_Approver`, `SYS_Config_Approver`), and name the approver for bulk-export requests.
- The Office Head holds 7 approval roles (void, allocation, valuation, waiver, tariff, access approval and management reporting). Delegate where staffing allows, without breaking the conflict rules.
- Confirm the legal references (Proclamations 818/2014, 721/2011 and 1321/2024, and the newer 1381/2017 E.C.) with the town legal office and the Tigray regional land bureau.

**Assumptions:** around 12,000–15,000 urban parcels at go-live; one land office site, with no branch offices in version 1; staff use desktop browsers (Chrome or Firefox); Tigrinya is the main UI language.
