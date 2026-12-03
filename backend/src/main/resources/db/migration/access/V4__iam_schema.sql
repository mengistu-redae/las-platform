-- Access control and segregation of duties (Section 8 of docs/system-design.md).
CREATE SCHEMA IF NOT EXISTS iam;

CREATE TABLE iam.matrix_version (
  version        VARCHAR(10) PRIMARY KEY,
  effective_from TIMESTAMPTZ NOT NULL,
  approved_by    VARCHAR(64) NOT NULL,
  source_doc_id  UUID,
  status         VARCHAR(15) NOT NULL
);

CREATE TABLE iam.role (
  code                 VARCHAR(40) PRIMARY KEY,
  module               VARCHAR(30) NOT NULL,
  role_type            VARCHAR(10) NOT NULL,
  default_scope        VARCHAR(20) NOT NULL,
  personal_data_level  VARCHAR(8) NOT NULL,
  risk                 VARCHAR(10) NOT NULL,
  description          TEXT NOT NULL,
  active               BOOLEAN NOT NULL,
  matrix_version       VARCHAR(10) NOT NULL REFERENCES iam.matrix_version(version)
);

CREATE TABLE iam.role_permission (
  role_code VARCHAR(40) NOT NULL REFERENCES iam.role(code),
  object    VARCHAR(40) NOT NULL,
  action    VARCHAR(15) NOT NULL,
  PRIMARY KEY (role_code, object, action)
);

CREATE TABLE iam.sod_rule (
  id              INT PRIMARY KEY,
  role_a_pattern  VARCHAR(60) NOT NULL,
  role_b_pattern  VARCHAR(60) NOT NULL,
  rule            VARCHAR(12) NOT NULL,
  control_code    VARCHAR(40),
  risk            TEXT NOT NULL
);

CREATE TABLE iam.bundle (
  code          VARCHAR(60) PRIMARY KEY,
  job_title_en  TEXT NOT NULL,
  job_title_ti  TEXT,
  default_scope VARCHAR(20) NOT NULL,
  notes         TEXT
);

CREATE TABLE iam.bundle_role (
  bundle_code VARCHAR(60) NOT NULL REFERENCES iam.bundle(code),
  role_code   VARCHAR(40) NOT NULL REFERENCES iam.role(code),
  PRIMARY KEY (bundle_code, role_code)
);

CREATE TABLE iam.assignment (
  id                   UUID PRIMARY KEY,
  user_id              VARCHAR(64),
  employee_id          VARCHAR(30) NOT NULL,
  bundle_code          VARCHAR(60) REFERENCES iam.bundle(code),
  role_code            VARCHAR(40) REFERENCES iam.role(code),
  scope_type           VARCHAR(15) NOT NULL,
  scope_values         TEXT[],
  valid_from           DATE NOT NULL,
  valid_to             DATE,
  status               VARCHAR(12) NOT NULL,
  requested_by         VARCHAR(64) NOT NULL,
  approved_by          VARCHAR(64),
  granted_by           VARCHAR(64),
  conditional_rule_ids INT[],
  control_acknowledged_by VARCHAR(64),
  next_review_at       DATE NOT NULL,
  CHECK (approved_by IS NULL OR approved_by <> requested_by),
  CHECK (granted_by IS NULL OR (granted_by <> approved_by AND granted_by <> requested_by)),
  CHECK ((bundle_code IS NULL) <> (role_code IS NULL))
);

CREATE INDEX ON iam.assignment (employee_id, status);
CREATE INDEX ON iam.assignment (user_id, status);

CREATE TABLE iam.access_review (
  id             UUID PRIMARY KEY,
  campaign       VARCHAR(20) NOT NULL,
  assignment_id  UUID NOT NULL REFERENCES iam.assignment(id),
  decision       VARCHAR(12),
  decided_by     VARCHAR(64),
  decided_at     TIMESTAMPTZ
);
