package org.las.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** LA_BAUnit — the "holding" (Section 5.1 of docs/system-design.md). */
@Entity
@Table(name = "ba_unit", schema = "registry")
public class BaUnit {

  @Id private UUID id;

  @Column(name = "holding_no", nullable = false)
  private String holdingNo;

  @Column(name = "holding_status", nullable = false)
  private String holdingStatus;

  @Column(name = "valid_from", nullable = false)
  private Instant validFrom;

  @Column(name = "valid_to")
  private Instant validTo;

  protected BaUnit() {}

  public BaUnit(String holdingNo, String holdingStatus) {
    this.id = UUID.randomUUID();
    this.holdingNo = holdingNo;
    this.holdingStatus = holdingStatus;
    this.validFrom = Instant.now();
  }

  public UUID id() {
    return id;
  }

  public String holdingNo() {
    return holdingNo;
  }

  public String holdingStatus() {
    return holdingStatus;
  }

  public Instant validTo() {
    return validTo;
  }
}
