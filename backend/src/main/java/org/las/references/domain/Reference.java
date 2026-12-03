package org.las.references.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One issued reference number (Section 9.4 of docs/system-design.md). */
@Entity
@Table(name = "reference", schema = "ref")
public class Reference {

  @Id private UUID id;

  @Column(name = "ref_no", nullable = false, unique = true)
  private String refNo;

  @Column(name = "ref_type", nullable = false)
  private String refType;

  @Column(name = "qr_token", nullable = false, unique = true)
  private String qrToken;

  @Column(nullable = false)
  private String status;

  @Column(name = "public_level", nullable = false)
  private String publicLevel;

  @Column(name = "entity_type")
  private String entityType;

  @Column(name = "entity_id")
  private UUID entityId;

  @Column(name = "issued_by", nullable = false)
  private String issuedBy;

  @Column(name = "external_ref")
  private String externalRef;

  @Column(name = "issued_at", nullable = false)
  private Instant issuedAt;

  @Column(name = "expires_at")
  private Instant expiresAt;

  protected Reference() {}

  public Reference(
      String refNo,
      String refType,
      String qrToken,
      String publicLevel,
      String entityType,
      UUID entityId,
      String issuedBy) {
    this.id = UUID.randomUUID();
    this.refNo = refNo;
    this.refType = refType;
    this.qrToken = qrToken;
    this.status = "ACTIVE";
    this.publicLevel = publicLevel;
    this.entityType = entityType;
    this.entityId = entityId;
    this.issuedBy = issuedBy;
    this.issuedAt = Instant.now();
  }

  public UUID id() {
    return id;
  }

  public String refNo() {
    return refNo;
  }

  public String refType() {
    return refType;
  }

  public String qrToken() {
    return qrToken;
  }

  public String entityType() {
    return entityType;
  }

  public UUID entityId() {
    return entityId;
  }
}
