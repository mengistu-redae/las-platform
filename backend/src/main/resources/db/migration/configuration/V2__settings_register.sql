-- Settings register (Section 4.1 of docs/system-design.md).
CREATE SCHEMA IF NOT EXISTS cfg;

CREATE TABLE cfg.setting_definition (
  key              VARCHAR(80) PRIMARY KEY,
  data_type        VARCHAR(20) NOT NULL,
  json_schema      JSONB NOT NULL,
  allowed_scopes   VARCHAR(60) NOT NULL,
  category         VARCHAR(40) NOT NULL,
  legal_reference_required BOOLEAN NOT NULL,
  default_value    JSONB NOT NULL,
  description_en   TEXT NOT NULL,
  description_ti   TEXT NOT NULL
);

CREATE TABLE cfg.setting_value (
  id               UUID PRIMARY KEY,
  key              VARCHAR(80) NOT NULL REFERENCES cfg.setting_definition(key),
  scope_type       VARCHAR(10) NOT NULL,
  scope_id         VARCHAR(40),
  value            JSONB NOT NULL,
  legal_reference  TEXT,
  reference_doc_id UUID,
  effective_from   TIMESTAMPTZ NOT NULL,
  effective_to     TIMESTAMPTZ,
  version          INT NOT NULL,
  status           VARCHAR(25) NOT NULL,
  proposed_by      VARCHAR(64) NOT NULL,
  confirmed_by     VARCHAR(64),
  reason           TEXT NOT NULL,
  CHECK (confirmed_by IS NULL OR confirmed_by <> proposed_by)
);

CREATE INDEX ON cfg.setting_value (key, scope_type, scope_id, status);

CREATE TABLE cfg.feature (
  id              UUID PRIMARY KEY,
  key             VARCHAR(80) NOT NULL,
  enabled         BOOLEAN NOT NULL,
  scope_type      VARCHAR(10) NOT NULL,
  scope_id        VARCHAR(40),
  effective_from  TIMESTAMPTZ NOT NULL,
  status          VARCHAR(25) NOT NULL,
  proposed_by     VARCHAR(64) NOT NULL,
  confirmed_by    VARCHAR(64),
  reason          TEXT NOT NULL,
  CHECK (confirmed_by IS NULL OR confirmed_by <> proposed_by)
);

CREATE INDEX ON cfg.feature (key, scope_type, scope_id, status);
