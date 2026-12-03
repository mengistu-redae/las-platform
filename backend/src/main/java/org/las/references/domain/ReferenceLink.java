package org.las.references.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reference_link", schema = "ref")
public class ReferenceLink {

  @Id private UUID id;

  @Column(name = "reference_id", nullable = false)
  private UUID referenceId;

  @Column(name = "linked_type", nullable = false)
  private String linkedType;

  @Column(name = "linked_id", nullable = false)
  private UUID linkedId;

  @Column(name = "link_role", nullable = false)
  private String linkRole;

  @Column(name = "valid_from", nullable = false)
  private Instant validFrom;

  @Column(name = "valid_to")
  private Instant validTo;

  @Column(name = "linked_by", nullable = false)
  private String linkedBy;

  protected ReferenceLink() {}

  public ReferenceLink(
      UUID referenceId, String linkedType, UUID linkedId, String linkRole, String linkedBy) {
    this.id = UUID.randomUUID();
    this.referenceId = referenceId;
    this.linkedType = linkedType;
    this.linkedId = linkedId;
    this.linkRole = linkRole;
    this.linkedBy = linkedBy;
    this.validFrom = Instant.now();
  }

  public String linkedType() {
    return linkedType;
  }

  public UUID linkedId() {
    return linkedId;
  }

  public String linkRole() {
    return linkRole;
  }
}
