-- Document upload and LADM source records (Section 4 / 5.1 of docs/system-design.md).
CREATE SCHEMA IF NOT EXISTS doc;

CREATE TABLE doc.document (
  id                UUID PRIMARY KEY,
  reference_id      UUID NOT NULL,
  original_filename VARCHAR(255) NOT NULL,
  content_type      VARCHAR(100) NOT NULL,
  size_bytes        BIGINT NOT NULL,
  sha256_checksum   CHAR(64) NOT NULL,
  storage_bucket    VARCHAR(63) NOT NULL,
  storage_key       VARCHAR(255) NOT NULL,
  uploaded_by       VARCHAR(64) NOT NULL,
  uploaded_at       TIMESTAMPTZ NOT NULL
);

CREATE TABLE doc.source (
  id            UUID PRIMARY KEY,
  source_type   VARCHAR(30) NOT NULL,  -- CONTRACT, COURT_DECISION, ADJUDICATION_RECORD, SURVEY_PLAN
  document_id   UUID NOT NULL REFERENCES doc.document(id),
  description   TEXT,
  issued_date   DATE,
  created_by    VARCHAR(64) NOT NULL,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
