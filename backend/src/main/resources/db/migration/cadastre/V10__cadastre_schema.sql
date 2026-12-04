-- Spatial units and parcel genealogy (Section 5.1, 5.2, 5.5 of docs/system-design.md).
-- Storage SRID: EPSG:20137 (Adindan / UTM zone 37N) per the jurisdiction profile's `crs` field
-- [OPEN: confirm with EGII, Section 15 item 2].
CREATE SCHEMA IF NOT EXISTS cadastre;

CREATE TABLE cadastre.spatial_unit (
  id                 UUID PRIMARY KEY,
  national_parcel_id VARCHAR(40) UNIQUE,
  local_parcel_no    VARCHAR(30) NOT NULL UNIQUE,
  display_alias      VARCHAR(40),
  legacy_parcel_nos  TEXT[],
  kebele_code        VARCHAR(10) NOT NULL,
  geom               geometry(MultiPolygon, 20137) NOT NULL,
  area_m2            NUMERIC(12,2) GENERATED ALWAYS AS (ST_Area(geom)) STORED,
  accuracy_class     VARCHAR(20) NOT NULL,
  survey_source_id   UUID,
  surveyor_id        UUID,
  survey_date        DATE,
  land_use           VARCHAR(30),
  lifecycle_status   VARCHAR(20) NOT NULL,
  origin             VARCHAR(20) NOT NULL,
  version            INT NOT NULL DEFAULT 1,
  valid_from         TIMESTAMPTZ NOT NULL DEFAULT now(),
  valid_to           TIMESTAMPTZ,
  created_by         VARCHAR(64) NOT NULL
);
CREATE INDEX ON cadastre.spatial_unit USING GIST (geom);
CREATE INDEX ON cadastre.spatial_unit (kebele_code) WHERE valid_to IS NULL;
CREATE INDEX ON cadastre.spatial_unit (lifecycle_status) WHERE valid_to IS NULL;

CREATE TABLE cadastre.parcel_lineage (
  id                  UUID PRIMARY KEY,
  parent_id           UUID NOT NULL REFERENCES cadastre.spatial_unit(id),
  child_id            UUID NOT NULL REFERENCES cadastre.spatial_unit(id),
  lineage_type        VARCHAR(25) NOT NULL,
  transaction_id       UUID NOT NULL,
  source_id            UUID,
  area_transferred_m2  NUMERIC(12,2),
  created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
  created_by           VARCHAR(64) NOT NULL,
  CHECK (parent_id <> child_id),
  UNIQUE (parent_id, child_id, transaction_id)
);
CREATE INDEX ON cadastre.parcel_lineage (parent_id);
CREATE INDEX ON cadastre.parcel_lineage (child_id);
CREATE INDEX ON cadastre.parcel_lineage (transaction_id);

-- Per-kebele running counter for local_parcel_no (`{jurisdiction}-{kebele}-{seq}`), the same
-- shape as the `references` module's per-type/per-year ReferenceSequence (M3).
CREATE TABLE cadastre.parcel_sequence (
  kebele_code VARCHAR(10) PRIMARY KEY,
  last_value  BIGINT NOT NULL
);
