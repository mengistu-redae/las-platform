package org.las.cadastre.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Parcel genealogy row (Section 5.5 of docs/system-design.md): one parent-child link per step. */
@Entity
@Table(name = "parcel_lineage", schema = "cadastre")
public class ParcelLineage {

  @Id private UUID id;

  @Column(name = "parent_id", nullable = false)
  private UUID parentId;

  @Column(name = "child_id", nullable = false)
  private UUID childId;

  @Column(name = "lineage_type", nullable = false)
  private String lineageType;

  @Column(name = "transaction_id", nullable = false)
  private UUID transactionId;

  @Column(name = "source_id")
  private UUID sourceId;

  @Column(name = "area_transferred_m2")
  private java.math.BigDecimal areaTransferredM2;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "created_by", nullable = false)
  private String createdBy;

  protected ParcelLineage() {}

  public ParcelLineage(
      UUID parentId,
      UUID childId,
      String lineageType,
      UUID transactionId,
      UUID sourceId,
      java.math.BigDecimal areaTransferredM2,
      String createdBy) {
    this.id = UUID.randomUUID();
    this.parentId = parentId;
    this.childId = childId;
    this.lineageType = lineageType;
    this.transactionId = transactionId;
    this.sourceId = sourceId;
    this.areaTransferredM2 = areaTransferredM2;
    this.createdAt = Instant.now();
    this.createdBy = createdBy;
  }

  public UUID id() {
    return id;
  }

  public UUID parentId() {
    return parentId;
  }

  public UUID childId() {
    return childId;
  }

  public String lineageType() {
    return lineageType;
  }

  public UUID transactionId() {
    return transactionId;
  }

  public Instant createdAt() {
    return createdAt;
  }
}
