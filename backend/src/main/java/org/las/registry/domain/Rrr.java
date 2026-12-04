package org.las.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * LA_RRR — a right, restriction or responsibility on a holding (Section 5.1 of
 * docs/system-design.md). {@code rrr_type} is reference data, not a Java enum (Section 5.3): the
 * legal tenure model isn't final.
 */
@Entity
@Table(name = "rrr", schema = "registry")
public class Rrr {

  @Id private UUID id;

  @Column(name = "ba_unit_id", nullable = false)
  private UUID baUnitId;

  @Column(name = "rrr_class", nullable = false)
  private String rrrClass;

  @Column(name = "rrr_type", nullable = false)
  private String rrrType;

  @Column(name = "lease_start")
  private LocalDate leaseStart;

  @Column(name = "lease_end")
  private LocalDate leaseEnd;

  @Column(name = "lease_price_etb")
  private BigDecimal leasePriceEtb;

  @Column(name = "source_id", nullable = false)
  private UUID sourceId;

  @Column(name = "transaction_id")
  private UUID transactionId;

  @Column(name = "valid_from", nullable = false)
  private Instant validFrom;

  @Column(name = "valid_to")
  private Instant validTo;

  @Column(nullable = false)
  private int version;

  protected Rrr() {}

  public Rrr(
      UUID baUnitId,
      String rrrClass,
      String rrrType,
      LocalDate leaseStart,
      LocalDate leaseEnd,
      BigDecimal leasePriceEtb,
      UUID sourceId,
      UUID transactionId) {
    this.id = UUID.randomUUID();
    this.baUnitId = baUnitId;
    this.rrrClass = rrrClass;
    this.rrrType = rrrType;
    this.leaseStart = leaseStart;
    this.leaseEnd = leaseEnd;
    this.leasePriceEtb = leasePriceEtb;
    this.sourceId = sourceId;
    this.transactionId = transactionId;
    this.validFrom = Instant.now();
    this.version = 1;
  }

  public UUID id() {
    return id;
  }

  public UUID baUnitId() {
    return baUnitId;
  }

  public String rrrClass() {
    return rrrClass;
  }

  public String rrrType() {
    return rrrType;
  }

  public int version() {
    return version;
  }

  public Instant validTo() {
    return validTo;
  }
}
