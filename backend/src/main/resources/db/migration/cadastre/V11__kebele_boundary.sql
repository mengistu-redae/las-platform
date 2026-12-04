-- Kebele boundary polygons, for the `pub.kebele_boundaries` GeoServer layer (Section 9.1). Not in
-- the design doc's data model (Section 5) — no kebele-boundary table is specified there. This is a
-- genuinely new, minimal table.
--
-- The three rows below are PLACEHOLDER demo geometry (simple adjacent rectangles), not real
-- surveyed boundaries. Real digitized kebele boundaries are deployment data and belong in each
-- town's config-package import once that pipeline exists; until then this seed only exists so the
-- `pub.kebele_boundaries` layer has something to render.
CREATE TABLE cadastre.kebele_boundary (
  id          UUID PRIMARY KEY,
  kebele_code VARCHAR(10) NOT NULL UNIQUE,
  name        VARCHAR(60) NOT NULL,
  geom        geometry(MultiPolygon, 20137) NOT NULL
);
CREATE INDEX ON cadastre.kebele_boundary USING GIST (geom);

INSERT INTO cadastre.kebele_boundary (id, kebele_code, name, geom) VALUES
  ('00000000-0000-0000-0000-00000000b001', '01', 'Kebele 01 (placeholder)',
    ST_Multi(ST_GeomFromText('POLYGON((500000 1500000, 500100 1500000, 500100 1500300, 500000 1500300, 500000 1500000))', 20137))),
  ('00000000-0000-0000-0000-00000000b002', '02', 'Kebele 02 (placeholder)',
    ST_Multi(ST_GeomFromText('POLYGON((500100 1500000, 500200 1500000, 500200 1500300, 500100 1500300, 500100 1500000))', 20137))),
  ('00000000-0000-0000-0000-00000000b003', '03', 'Kebele 03 (placeholder)',
    ST_Multi(ST_GeomFromText('POLYGON((500200 1500000, 500300 1500000, 500300 1500300, 500200 1500300, 500200 1500000))', 20137)));
