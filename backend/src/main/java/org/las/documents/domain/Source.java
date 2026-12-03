package org.las.documents.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** An LADM source record (Section 5.1: LA_AdministrativeSource / LA_SpatialSource → doc.source). */
@Entity
@Table(name = "source", schema = "doc")
public class Source {

  @Id private UUID id;

  @Column(name = "source_type", nullable = false)
  private String sourceType;

  @Column(name = "document_id", nullable = false)
  private UUID documentId;

  private String description;

  @Column(name = "issued_date")
  private LocalDate issuedDate;

  @Column(name = "created_by", nullable = false)
  private String createdBy;

  protected Source() {}

  public Source(
      String sourceType,
      UUID documentId,
      String description,
      LocalDate issuedDate,
      String createdBy) {
    this.id = UUID.randomUUID();
    this.sourceType = sourceType;
    this.documentId = documentId;
    this.description = description;
    this.issuedDate = issuedDate;
    this.createdBy = createdBy;
  }

  public UUID id() {
    return id;
  }

  public String sourceType() {
    return sourceType;
  }

  public UUID documentId() {
    return documentId;
  }
}
