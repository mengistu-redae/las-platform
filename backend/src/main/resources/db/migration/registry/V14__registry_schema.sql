-- Basic administrative units, rights/restrictions/responsibilities and holder links (Section 5.1,
-- 5.2 of docs/system-design.md).
CREATE SCHEMA IF NOT EXISTS registry;

-- Needed for the EXCLUDE USING gist constraints below (equality + overlapping time-range checks
-- on non-range columns like uuid require btree_gist's operator classes).
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE registry.ba_unit (
  id             UUID PRIMARY KEY,
  holding_no     VARCHAR(30) UNIQUE NOT NULL,
  holding_status VARCHAR(20) NOT NULL,
  valid_from     TIMESTAMPTZ NOT NULL,
  valid_to       TIMESTAMPTZ
);

-- Holding <-> parcel: many-to-many and time-versioned (one holding may cover several parcels; a
-- parcel may belong to several holdings, e.g. condominium common areas).
CREATE TABLE registry.ba_unit_spatial_unit (
  ba_unit_id        UUID NOT NULL REFERENCES registry.ba_unit(id),
  spatial_unit_id   UUID NOT NULL,
  relationship_type VARCHAR(30) NOT NULL,
  transaction_id    UUID NOT NULL,
  valid_from        TIMESTAMPTZ NOT NULL,
  valid_to          TIMESTAMPTZ,
  PRIMARY KEY (ba_unit_id, spatial_unit_id, valid_from),
  EXCLUDE USING gist (ba_unit_id WITH =, spatial_unit_id WITH =,
                      tstzrange(valid_from, valid_to) WITH &&)
);
CREATE INDEX ON registry.ba_unit_spatial_unit (spatial_unit_id) WHERE valid_to IS NULL;

CREATE TABLE registry.rrr (
  id             UUID PRIMARY KEY,
  ba_unit_id     UUID NOT NULL REFERENCES registry.ba_unit(id),
  rrr_class      VARCHAR(15) NOT NULL,
  rrr_type       VARCHAR(40) NOT NULL,
  lease_start    DATE,
  lease_end      DATE,
  lease_price_etb NUMERIC(14,2),
  source_id      UUID NOT NULL, -- legal basis (doc.source); reference by id only (cross-module)
  transaction_id UUID,
  valid_from     TIMESTAMPTZ NOT NULL,
  valid_to       TIMESTAMPTZ,
  version        INT NOT NULL DEFAULT 1
);
CREATE INDEX ON registry.rrr (ba_unit_id) WHERE valid_to IS NULL;

-- Holder <-> right: time-versioned, so every past holder and share stays traceable.
CREATE TABLE registry.rrr_party (
  id             UUID PRIMARY KEY,
  rrr_id         UUID NOT NULL REFERENCES registry.rrr(id),
  party_id       UUID NOT NULL,
  role           VARCHAR(20) NOT NULL,
  share_num      INT,
  share_den      INT,
  source_id      UUID NOT NULL, -- legal basis (doc.source); reference by id only (cross-module)
  transaction_id UUID NOT NULL,
  version        INT NOT NULL DEFAULT 1,
  valid_from     TIMESTAMPTZ NOT NULL,
  valid_to       TIMESTAMPTZ,
  EXCLUDE USING gist (rrr_id WITH =, party_id WITH =, role WITH =,
                      tstzrange(valid_from, valid_to) WITH &&)
);
CREATE INDEX ON registry.rrr_party (party_id) WHERE valid_to IS NULL;
CREATE INDEX ON registry.rrr_party (rrr_id) WHERE valid_to IS NULL;

-- Running counter for holding_no ({jurisdiction}-H{seq:06d}), same shape as M4's parcel_sequence.
CREATE TABLE registry.holding_sequence (
  singleton   BOOLEAN PRIMARY KEY DEFAULT true CHECK (singleton),
  last_value  BIGINT NOT NULL
);
