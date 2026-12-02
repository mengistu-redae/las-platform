# ADR 0002: Document storage uses SeaweedFS instead of MinIO

## Status

Accepted

## Context

`docs/system-design.md` Section 2 names MinIO as the document storage technology, marked
`[DECISION]`. Milestone M1 brings up the full Docker Compose stack for the first time. Bringing
up the `minio` service failed:

- `docker.io/minio/minio` — the repository has been deleted outright (`{"message":"object not
  found"}` from Docker Hub's own API), not merely access-restricted.
- `quay.io/minio/minio` — returns `401 UNAUTHORIZED` even after a successful `docker login
  quay.io`; querying quay.io's API confirms the repository requires a specific MinIO subscription
  entitlement, not just any quay.io account.
- `ghcr.io/minio/minio` — `denied`; not publicly pullable either.

As of December 2026, there is no freely pullable official MinIO container image. This was raised
with the project owner per `CLAUDE.md`'s rule to stop and ask rather than silently change the
design's intent, and the owner chose to replace MinIO with SeaweedFS rather than stub the service
or wait for MinIO access.

## Decision

Use **SeaweedFS**'s S3 gateway as the document storage service everywhere `docs/system-design.md`
specified MinIO: scanned deeds, photos and generated certificates (Section 2); the `documents`
module's storage client (Section 4); the legacy-migration digitisation step (Section 9.5); backup
replication (Section 13); and the bucket names `las-documents`, `las-certificates`,
`las-imports` (Section 13.1), which are unchanged.

SeaweedFS exposes an S3-compatible API, so the `documents` module's infrastructure adapter
(built in M3) talks to it exactly as it would have talked to MinIO — this is a container-image
substitution, not an API or bucket-model change.

## Consequences

- `docs/system-design.md` is updated at every point it named MinIO (Section 2 stack table,
  Section 3 architecture diagram, Section 4 module table, Section 9.5, Section 13, Section 13.1,
  the `CLAUDE.md` starter snippet), per the rule that the design document is updated first when a
  decision changes.
- `infra/docker-compose.yml`'s `minio` service is replaced by a `documents-store` service running
  SeaweedFS's combined `server` mode with its S3 API enabled, still using the `las-documents`,
  `las-certificates` and `las-imports` bucket names.
- If MinIO access becomes available again later (a subscription, or a new free distribution
  channel), switching back is a Compose-file and ADR change only — no module code depends on
  MinIO specifically, only on the S3 API.
