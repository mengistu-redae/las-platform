package org.las.configuration.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A module, service or integration switch (Section 4.1: "cfg.feature"). */
@Entity
@Table(name = "feature", schema = "cfg")
public class Feature {

  @Id private UUID id;

  @Column(nullable = false)
  private String key;

  @Column(nullable = false)
  private boolean enabled;

  @Column(name = "scope_type", nullable = false)
  private String scopeType;

  @Column(name = "scope_id")
  private String scopeId;

  @Column(name = "effective_from", nullable = false)
  private Instant effectiveFrom;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private SettingStatus status;

  @Column(name = "proposed_by", nullable = false)
  private String proposedBy;

  @Column(name = "confirmed_by")
  private String confirmedBy;

  @Column(nullable = false)
  private String reason;

  protected Feature() {}

  public Feature(
      String key,
      boolean enabled,
      String scopeType,
      String scopeId,
      String proposedBy,
      String reason) {
    this.id = UUID.randomUUID();
    this.key = key;
    this.enabled = enabled;
    this.scopeType = scopeType;
    this.scopeId = scopeId;
    this.proposedBy = proposedBy;
    this.reason = reason;
    this.status = SettingStatus.PENDING_CONFIRMATION;
    this.effectiveFrom = Instant.now();
  }

  public void confirm(String confirmedBy) {
    this.confirmedBy = confirmedBy;
    this.status = SettingStatus.ACTIVE;
    this.effectiveFrom = Instant.now();
  }

  public void supersede() {
    this.status = SettingStatus.SUPERSEDED;
  }

  public UUID id() {
    return id;
  }

  public String key() {
    return key;
  }

  public boolean enabled() {
    return enabled;
  }

  public String scopeType() {
    return scopeType;
  }

  public String scopeId() {
    return scopeId;
  }

  public SettingStatus status() {
    return status;
  }

  public String proposedBy() {
    return proposedBy;
  }
}
