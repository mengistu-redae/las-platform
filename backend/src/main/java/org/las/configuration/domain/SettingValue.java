package org.las.configuration.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "setting_value", schema = "cfg")
public class SettingValue {

  @Id private UUID id;

  @Column(nullable = false)
  private String key;

  @Column(name = "scope_type", nullable = false)
  private String scopeType;

  @Column(name = "scope_id")
  private String scopeId;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(nullable = false)
  private String value;

  @Column(name = "legal_reference")
  private String legalReference;

  @Column(name = "effective_from", nullable = false)
  private Instant effectiveFrom;

  @Column(name = "effective_to")
  private Instant effectiveTo;

  @Column(nullable = false)
  private int version;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private SettingStatus status;

  @Column(name = "proposed_by", nullable = false)
  private String proposedBy;

  @Column(name = "confirmed_by")
  private String confirmedBy;

  @Column(nullable = false)
  private String reason;

  protected SettingValue() {}

  public SettingValue(
      String key,
      String scopeType,
      String scopeId,
      String value,
      String legalReference,
      String proposedBy,
      String reason,
      int version) {
    this.id = UUID.randomUUID();
    this.key = key;
    this.scopeType = scopeType;
    this.scopeId = scopeId;
    this.value = value;
    this.legalReference = legalReference;
    this.proposedBy = proposedBy;
    this.reason = reason;
    this.version = version;
    this.status = SettingStatus.PENDING_CONFIRMATION;
    this.effectiveFrom = Instant.now();
  }

  public void confirm(String confirmedBy) {
    if (confirmedBy.equals(proposedBy)) {
      throw new IllegalStateException("confirmedBy must differ from proposedBy");
    }
    this.confirmedBy = confirmedBy;
    this.status = SettingStatus.ACTIVE;
    this.effectiveFrom = Instant.now();
  }

  public void supersede() {
    this.status = SettingStatus.SUPERSEDED;
    this.effectiveTo = Instant.now();
  }

  public UUID id() {
    return id;
  }

  public String key() {
    return key;
  }

  public String scopeType() {
    return scopeType;
  }

  public String scopeId() {
    return scopeId;
  }

  public String value() {
    return value;
  }

  public int version() {
    return version;
  }

  public SettingStatus status() {
    return status;
  }

  public String proposedBy() {
    return proposedBy;
  }

  public String confirmedBy() {
    return confirmedBy;
  }

  public Instant effectiveFrom() {
    return effectiveFrom;
  }
}
