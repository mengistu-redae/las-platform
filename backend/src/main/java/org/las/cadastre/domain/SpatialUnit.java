package org.las.cadastre.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Geometry;

/**
 * LA_SpatialUnit (Section 5.1 of docs/system-design.md). A legal record: versioned, never updated
 * or deleted in place (Section 5.3). Register/subdivide/consolidate close the current version
 * (lifecycle {@code RETIRED}) and insert new rows, rather than reuse {@code VersioningHelper}
 * directly — subdivision and consolidation are N:M, not the 1:1 shape that helper assumes.
 */
@Entity
@Table(name = "spatial_unit", schema = "cadastre")
public class SpatialUnit {

  @Id private UUID id;

  @Column(name = "national_parcel_id")
  private String nationalParcelId;

  @Column(name = "local_parcel_no", nullable = false)
  private String localParcelNo;

  @Column(name = "display_alias")
  private String displayAlias;

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(name = "legacy_parcel_nos")
  private String[] legacyParcelNos;

  @Column(name = "kebele_code", nullable = false)
  private String kebeleCode;

  @Column(nullable = false)
  private Geometry geom;

  @Column(name = "area_m2", insertable = false, updatable = false)
  private java.math.BigDecimal areaM2;

  @Column(name = "accuracy_class", nullable = false)
  private String accuracyClass;

  @Column(name = "survey_source_id")
  private UUID surveySourceId;

  @Column(name = "surveyor_id")
  private UUID surveyorId;

  @Column(name = "survey_date")
  private LocalDate surveyDate;

  @Column(name = "land_use")
  private String landUse;

  @Column(name = "lifecycle_status", nullable = false)
  private String lifecycleStatus;

  @Column(nullable = false)
  private String origin;

  @Column(nullable = false)
  private int version;

  @Column(name = "valid_from", nullable = false)
  private Instant validFrom;

  @Column(name = "valid_to")
  private Instant validTo;

  @Column(name = "created_by", nullable = false)
  private String createdBy;

  protected SpatialUnit() {}

  public SpatialUnit(
      String nationalParcelId,
      String localParcelNo,
      String kebeleCode,
      Geometry geom,
      String accuracyClass,
      UUID surveySourceId,
      UUID surveyorId,
      LocalDate surveyDate,
      String landUse,
      String lifecycleStatus,
      String origin,
      int version,
      String createdBy) {
    this.id = UUID.randomUUID();
    this.nationalParcelId = nationalParcelId;
    this.localParcelNo = localParcelNo;
    this.kebeleCode = kebeleCode;
    this.geom = geom;
    this.accuracyClass = accuracyClass;
    this.surveySourceId = surveySourceId;
    this.surveyorId = surveyorId;
    this.surveyDate = surveyDate;
    this.landUse = landUse;
    this.lifecycleStatus = lifecycleStatus;
    this.origin = origin;
    this.version = version;
    this.validFrom = Instant.now();
    this.createdBy = createdBy;
  }

  /** Closes this version: lifecycle becomes RETIRED, kept as history (Section 5.4). */
  public void retire() {
    this.lifecycleStatus = "RETIRED";
    this.validTo = Instant.now();
  }

  /**
   * A display-only suffix (e.g. "-A", "-B") for a subdivision's children, never a key (Section 5.5:
   * "A suffix... may be stored as a display_alias only").
   */
  public void assignDisplayAlias(String displayAlias) {
    this.displayAlias = displayAlias;
  }

  public UUID id() {
    return id;
  }

  public String nationalParcelId() {
    return nationalParcelId;
  }

  public String localParcelNo() {
    return localParcelNo;
  }

  public String displayAlias() {
    return displayAlias;
  }

  public List<String> legacyParcelNos() {
    return legacyParcelNos == null ? List.of() : List.of(legacyParcelNos);
  }

  public String kebeleCode() {
    return kebeleCode;
  }

  public Geometry geom() {
    return geom;
  }

  public java.math.BigDecimal areaM2() {
    return areaM2;
  }

  public String accuracyClass() {
    return accuracyClass;
  }

  public UUID surveySourceId() {
    return surveySourceId;
  }

  public UUID surveyorId() {
    return surveyorId;
  }

  public LocalDate surveyDate() {
    return surveyDate;
  }

  public String landUse() {
    return landUse;
  }

  public String lifecycleStatus() {
    return lifecycleStatus;
  }

  public String origin() {
    return origin;
  }

  public int version() {
    return version;
  }

  public Instant validTo() {
    return validTo;
  }

  public String createdBy() {
    return createdBy;
  }
}
