-- Append-only, hash-chained audit log (Section 8.3 of docs/system-design.md).
CREATE SCHEMA IF NOT EXISTS audit;

CREATE TABLE audit.event (
  seq              BIGSERIAL PRIMARY KEY,
  occurred_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  actor_id         VARCHAR(64) NOT NULL,
  actor_roles      TEXT,
  action           VARCHAR(60) NOT NULL,
  permission       VARCHAR(60),
  entity_type      VARCHAR(60) NOT NULL,
  entity_id        VARCHAR(64) NOT NULL,
  before_json      JSONB,
  after_json       JSONB,
  reason           TEXT,
  decision_ref     TEXT,
  request_id       VARCHAR(64),
  client_ip        VARCHAR(45),
  device_id        VARCHAR(128),
  user_agent       TEXT,
  auth_session_id  VARCHAR(128),
  prev_hash        CHAR(64),
  hash             CHAR(64) NOT NULL
);

CREATE INDEX ON audit.event (entity_type, entity_id);
CREATE INDEX ON audit.event (actor_id);

-- Insert-only enforcement (Section 8.3: "The table is insert-only ... a trigger rejects
-- [update/delete]"). This is the primary, DB-level enforcement; a separately-privileged
-- application role is deferred to the M10 hardening milestone.
CREATE FUNCTION audit.reject_event_mutation() RETURNS TRIGGER AS $$
BEGIN
  RAISE EXCEPTION 'audit.event is insert-only: % not permitted', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER audit_event_no_update
  BEFORE UPDATE ON audit.event
  FOR EACH ROW EXECUTE FUNCTION audit.reject_event_mutation();

CREATE TRIGGER audit_event_no_delete
  BEFORE DELETE ON audit.event
  FOR EACH ROW EXECUTE FUNCTION audit.reject_event_mutation();
