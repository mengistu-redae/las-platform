-- LA_Party / LA_GroupParty (Section 5.1 of docs/system-design.md). Legal record: versioned, never
-- updated or deleted in place (Section 5.3).
CREATE SCHEMA IF NOT EXISTS party;

CREATE TABLE party.party (
  id          UUID PRIMARY KEY,
  party_type  VARCHAR(20) NOT NULL,  -- NATURAL_PERSON, GROUP, NON_NATURAL
  name        TEXT NOT NULL,
  id_number   VARCHAR(40),
  phone       VARCHAR(30),
  email       VARCHAR(255),
  address     TEXT,
  valid_from  TIMESTAMPTZ NOT NULL DEFAULT now(),
  valid_to    TIMESTAMPTZ,
  version     INT NOT NULL DEFAULT 1,
  created_by  VARCHAR(64) NOT NULL
);
CREATE INDEX ON party.party (name) WHERE valid_to IS NULL;
CREATE INDEX ON party.party (id_number) WHERE valid_to IS NULL;

CREATE TABLE party.group_member (
  id               UUID PRIMARY KEY,
  group_party_id   UUID NOT NULL REFERENCES party.party(id),
  member_party_id  UUID NOT NULL REFERENCES party.party(id),
  relationship_type VARCHAR(30) NOT NULL,  -- SPOUSE, HEIR, ASSOCIATION_MEMBER, ...
  share_num        INT,
  share_den        INT,
  valid_from       TIMESTAMPTZ NOT NULL DEFAULT now(),
  valid_to         TIMESTAMPTZ,
  CHECK (group_party_id <> member_party_id)
);
CREATE INDEX ON party.group_member (group_party_id) WHERE valid_to IS NULL;
