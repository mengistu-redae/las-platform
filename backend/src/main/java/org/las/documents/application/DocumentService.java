package org.las.documents.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.las.audit.api.AuditRecorder;
import org.las.documents.domain.Document;
import org.las.documents.infrastructure.DocumentRepository;
import org.las.documents.infrastructure.DocumentStorageClient;
import org.las.references.api.IssuedReference;
import org.las.references.api.ReferenceIssuer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Upload and retrieval with a SHA-256 checksum (Section 4 of docs/system-design.md; M3's AC:
 * "uploaded file retrievable; SHA-256 stored").
 */
@Service
public class DocumentService {

  private final DocumentRepository documents;
  private final DocumentStorageClient storage;
  private final ReferenceIssuer referenceIssuer;
  private final AuditRecorder auditRecorder;
  private final ObjectMapper objectMapper;

  public DocumentService(
      DocumentRepository documents,
      DocumentStorageClient storage,
      ReferenceIssuer referenceIssuer,
      AuditRecorder auditRecorder,
      ObjectMapper objectMapper) {
    this.documents = documents;
    this.storage = storage;
    this.referenceIssuer = referenceIssuer;
    this.auditRecorder = auditRecorder;
    this.objectMapper = objectMapper;
  }

  public record DownloadedDocument(byte[] content, String filename, String contentType) {}

  @Transactional
  public Document upload(
      byte[] content, String originalFilename, String contentType, String uploadedBy) {
    IssuedReference reference = referenceIssuer.issue("DOCUMENT", "DOCUMENT", null, uploadedBy);
    DocumentStorageClient.StoredObject stored = storage.store(content, contentType);

    Document document =
        new Document(
            reference.id(),
            originalFilename,
            contentType,
            stored.sizeBytes(),
            stored.sha256Checksum(),
            stored.bucket(),
            stored.key(),
            uploadedBy);
    documents.save(document);

    auditRecorder.record(
        new DocumentAuditEvent(
            uploadedBy,
            "DOCUMENT_UPLOADED",
            "FRONT_OFFICE:CREATE_EDIT",
            "DOCUMENT",
            document.id().toString(),
            null,
            toJson(Map.of("sha256Checksum", stored.sha256Checksum())),
            null,
            null));
    return document;
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
      return null;
    }
  }

  public DownloadedDocument download(UUID documentId) {
    Document document =
        documents
            .findById(documentId)
            .orElseThrow(() -> new IllegalArgumentException("Unknown document"));
    byte[] content = storage.retrieve(document.storageBucket(), document.storageKey());
    if (!document.sha256Checksum().equals(DocumentStorageClient.sha256(content))) {
      throw new DocumentCorruptedException(documentId.toString());
    }
    return new DownloadedDocument(content, document.originalFilename(), document.contentType());
  }
}
