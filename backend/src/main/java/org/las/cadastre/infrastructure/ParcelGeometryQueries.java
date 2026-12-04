package org.las.cadastre.infrastructure;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.locationtech.jts.geom.Geometry;
import org.springframework.stereotype.Component;

/**
 * GeoJSON (RFC 7946, EPSG:4326, Section 7.1) in and out of the storage SRID, and the spatial
 * predicates the overlap/area rules (Section 5.3, 5.5) need. Done in PostgreSQL/PostGIS itself — no
 * GeoTools/CRS library on the JVM side; Hibernate Spatial only carries the {@link Geometry} value
 * in and out of native query parameters and results.
 */
@Component
public class ParcelGeometryQueries {

  /** The storage SRID (Adindan / UTM zone 37N) [OPEN: confirm with EGII, Section 15 item 2]. */
  public static final int STORAGE_SRID = 20137;

  private static final int GEOJSON_SRID = 4326;

  @PersistenceContext private EntityManager em;

  /** Parses a GeoJSON geometry (EPSG:4326) and reprojects it to the storage SRID. */
  public Geometry fromGeoJson(String geoJson) {
    return (Geometry)
        em.createNativeQuery(
                "SELECT ST_Multi(ST_Transform(ST_SetSRID(ST_GeomFromGeoJSON(?1), %d), %d))"
                    .formatted(GEOJSON_SRID, STORAGE_SRID),
                Geometry.class)
            .setParameter(1, geoJson)
            .getSingleResult();
  }

  /** Reprojects a storage-SRID geometry to EPSG:4326 and serialises it as GeoJSON text. */
  public String toGeoJson(Geometry storageGeom) {
    return (String)
        em.createNativeQuery("SELECT ST_AsGeoJSON(ST_Transform(?1, %d))".formatted(GEOJSON_SRID))
            .setParameter(1, storageGeom)
            .getSingleResult();
  }

  /** Area, in m2, of a storage-SRID geometry. */
  public double areaOf(Geometry storageGeom) {
    Number area =
        (Number)
            em.createNativeQuery("SELECT ST_Area(?1)")
                .setParameter(1, storageGeom)
                .getSingleResult();
    return area.doubleValue();
  }

  /**
   * Current (non-RETIRED) parcels whose geometry intersects the candidate, as [id, overlapAreaM2,
   * lifecycleStatus] rows. Callers filter out ids they expect to intersect on purpose (e.g. a
   * parent being subdivided) themselves — keeping the id exclusion in Java avoids binding a UUID
   * array parameter to a native query.
   */
  @SuppressWarnings("unchecked")
  public List<Object[]> overlapsOf(Geometry candidate) {
    return em.createNativeQuery(
            """
            SELECT su.id, ST_Area(ST_Intersection(su.geom, ?1))
            FROM cadastre.spatial_unit su
            WHERE su.valid_to IS NULL AND su.lifecycle_status <> 'RETIRED'
              AND ST_Intersects(su.geom, ?1)
            """)
        .setParameter(1, candidate)
        .getResultList();
  }

  /**
   * Ids of current (non-RETIRED) parcels intersecting a map-extent bbox given in EPSG:4326 (OGC
   * {@code minLon,minLat,maxLon,maxLat}) — the "map viewport" search path, backed by the GIST index
   * on {@code geom} (Section 11's perf target).
   */
  @SuppressWarnings("unchecked")
  public List<UUID> idsWithinBbox(double minLon, double minLat, double maxLon, double maxLat) {
    return em.createNativeQuery(
            """
            SELECT su.id FROM cadastre.spatial_unit su
            WHERE su.valid_to IS NULL AND su.lifecycle_status <> 'RETIRED'
              AND ST_Intersects(su.geom, ST_Transform(ST_MakeEnvelope(?1, ?2, ?3, ?4, %d), %d))
            """
                .formatted(GEOJSON_SRID, STORAGE_SRID))
        .setParameter(1, minLon)
        .setParameter(2, minLat)
        .setParameter(3, maxLon)
        .setParameter(4, maxLat)
        .getResultList();
  }

  /** Area, in m2, of the overlap (if any) between two geometries. */
  public BigDecimal overlapArea(Geometry a, Geometry b) {
    Number area =
        (Number)
            em.createNativeQuery("SELECT ST_Area(ST_Intersection(?1, ?2))")
                .setParameter(1, a)
                .setParameter(2, b)
                .getSingleResult();
    return BigDecimal.valueOf(area.doubleValue());
  }
}
