-- Read-only views for GeoServer (Section 9.1): "Layers are published from read-only database
-- views in schema pub... no personal data." spatial_unit carries no personal data, so these
-- views expose everything except internal audit/version bookkeeping.
CREATE SCHEMA IF NOT EXISTS pub;

CREATE VIEW pub.parcels_current AS
SELECT
  id,
  local_parcel_no,
  national_parcel_id,
  kebele_code,
  lifecycle_status,
  land_use,
  area_m2,
  geom
FROM cadastre.spatial_unit
WHERE valid_to IS NULL AND lifecycle_status <> 'RETIRED';

CREATE VIEW pub.kebele_boundaries AS
SELECT id, kebele_code, name, geom
FROM cadastre.kebele_boundary;
