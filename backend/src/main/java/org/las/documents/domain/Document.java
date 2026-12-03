package org.las.documents.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Upload metadata (Section 4 of docs/system-design.md: "Upload, scanning metadata ..."). */
@Entity
@Table(name = "document", schema = "doc")
public class Document {

  @Id private UUID id;

  @Column(name = "reference_id", nullable = false)
  private UUID referenceId;

  @Column(name = "original_filename", nullable = false)
  private String originalFilename;

  @Column(name = "content_type", nullable = false)
  private String contentType;

  @Column(name = "size_bytes", nullable = false)
  private long sizeBytes;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "sha256_checksum", nullable = false, length = 64)
  private String sha256Checksum;

  @Column(name = "storage_bucket", nullable = false)
  private String storageBucket;

  @Column(name = "storage_key", nullable = false)
  private String storageKey;

  @Column(name = "uploaded_by", nullable = false)
  private String uploadedBy;

  @Column(name = "uploaded_at", nullable = false)
  private Instant uploadedAt;

  protected Document() {}

  public Document(
      UUID referenceId,
      String originalFilename,
      String contentType,
      long sizeBytes,
      String sha256Checksum,
      String storageBucket,
      String storageKey,
      String uploadedBy) {
    this.id = UUID.randomUUID();
    this.referenceId = referenceId;
    this.originalFilename = originalFilename;
    this.contentType = contentType;
    this.sizeBytes = sizeBytes;
    this.sha256Checksum = sha256Checksum;
    this.storageBucket = storageBucket;
    this.storageKey = storageKey;
    this.uploadedBy = uploadedBy;
    this.uploadedAt = Instant.now();
  }

  public UUID id() {
    return id;
  }

  public UUID referenceId() {
    return referenceId;
  }

  public String originalFilename() {
    return originalFilename;
  }

  public String contentType() {
    return contentType;
  }

  public long sizeBytes() {
    return sizeBytes;
  }

  public String sha256Checksum() {
    return sha256Checksum;
  }

  public String storageBucket() {
    return storageBucket;
  }

  public String storageKey() {
    return storageKey;
  }
}
