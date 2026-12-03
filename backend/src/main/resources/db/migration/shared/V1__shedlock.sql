-- ShedLock's own table (Section 2 of docs/system-design.md: "Spring Scheduling + ShedLock").
CREATE SCHEMA IF NOT EXISTS shared;

CREATE TABLE shared.shedlock (
  name       VARCHAR(64)  NOT NULL PRIMARY KEY,
  lock_until TIMESTAMPTZ  NOT NULL,
  locked_at  TIMESTAMPTZ  NOT NULL,
  locked_by  VARCHAR(255) NOT NULL
);
