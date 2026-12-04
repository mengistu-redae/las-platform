package org.las.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Holding &lt;-&gt; parcel link (Section 5.2 of docs/system-design.md): many-to-many and
 * time-versioned — a holding may cover several parcels, a parcel may belong to several holdings
 * (e.g. condominium common areas).
 */
@Entity
@Table(name = "ba_unit_spatial_unit", schema = "registry")
public class BaUnitSpatialUnit {

  @EmbeddedId private Id id;

  @Column(name = "relationship_type", nullable = false)
  private String relationshipType;

  @Column(name = "transaction_id", nullable = false)
  private UUID transactionId;

  @Column(name = "valid_to")
  private Instant validTo;

  protected BaUnitSpatialUnit() {}

  public BaUnitSpatialUnit(
      UUID baUnitId, UUID spatialUnitId, String relationshipType, UUID transactionId) {
    this.id = new Id(baUnitId, spatialUnitId, Instant.now());
    this.relationshipType = relationshipType;
    this.transactionId = transactionId;
  }

  public UUID baUnitId() {
    return id.baUnitId;
  }

  public UUID spatialUnitId() {
    return id.spatialUnitId;
  }

  public String relationshipType() {
    return relationshipType;
  }

  @Embeddable
  public static class Id implements Serializable {
    @Column(name = "ba_unit_id")
    private UUID baUnitId;

    @Column(name = "spatial_unit_id")
    private UUID spatialUnitId;

    @Column(name = "valid_from")
    private Instant validFrom;

    protected Id() {}

    Id(UUID baUnitId, UUID spatialUnitId, Instant validFrom) {
      this.baUnitId = baUnitId;
      this.spatialUnitId = spatialUnitId;
      this.validFrom = validFrom;
    }

    @Override
    public boolean equals(Object o) {
      if (!(o instanceof Id other)) return false;
      return Objects.equals(baUnitId, other.baUnitId)
          && Objects.equals(spatialUnitId, other.spatialUnitId)
          && Objects.equals(validFrom, other.validFrom);
    }

    @Override
    public int hashCode() {
      return Objects.hash(baUnitId, spatialUnitId, validFrom);
    }
  }
}
