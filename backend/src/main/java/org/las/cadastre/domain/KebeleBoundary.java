package org.las.cadastre.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.locationtech.jts.geom.Geometry;

/**
 * Kebele boundary polygon, published as the {@code pub.kebele_boundaries} GeoServer layer (Section
 * 9.1). Read-only from this module's point of view in M4 — seeded as placeholder demo data; real
 * digitized boundaries are future deployment data.
 */
@Entity
@Table(name = "kebele_boundary", schema = "cadastre")
public class KebeleBoundary {

  @Id private UUID id;

  @Column(name = "kebele_code", nullable = false)
  private String kebeleCode;

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private Geometry geom;

  protected KebeleBoundary() {}

  public UUID id() {
    return id;
  }

  public String kebeleCode() {
    return kebeleCode;
  }

  public String name() {
    return name;
  }

  public Geometry geom() {
    return geom;
  }
}
