-- Application numbers, QR identification (Section 9.4 of docs/system-design.md). M3 only ever
-- issues DOCUMENT-type references; APPLICATION/QMS reservation flow is M6.
CREATE SCHEMA IF NOT EXISTS ref;

CREATE TABLE ref.reference (
  id           UUID PRIMARY KEY,
  ref_no       VARCHAR(40) UNIQUE NOT NULL,
  ref_type     VARCHAR(20) NOT NULL,
  qr_token     VARCHAR(64) UNIQUE NOT NULL,
  status       VARCHAR(15) NOT NULL,
  public_level VARCHAR(10) NOT NULL,
  entity_type  VARCHAR(30),
  entity_id    UUID,
  issued_by    VARCHAR(64) NOT NULL,
  external_ref VARCHAR(64),
  issued_at    TIMESTAMPTZ NOT NULL,
  expires_at   TIMESTAMPTZ
);

CREATE INDEX ON ref.reference (ref_type, entity_type, entity_id);

CREATE TABLE ref.reference_link (
  id           UUID PRIMARY KEY,
  reference_id UUID NOT NULL REFERENCES ref.reference(id),
  linked_type  VARCHAR(20) NOT NULL,
  linked_id    UUID NOT NULL,
  link_role    VARCHAR(20) NOT NULL,
  valid_from   TIMESTAMPTZ NOT NULL,
  valid_to     TIMESTAMPTZ,
  linked_by    VARCHAR(64) NOT NULL
);
CREATE INDEX ON ref.reference_link (linked_type, linked_id);

-- Per reference-type, per-year sequence used by ReferenceNumberFormat.
CREATE TABLE ref.sequence (
  ref_type   VARCHAR(20) NOT NULL,
  year       INT NOT NULL,
  last_value BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (ref_type, year)
);
