package org.las.documents.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.las.audit.api.AuditRecorder;
import org.las.documents.api.IssuedSource;
import org.las.documents.api.SourceCreator;
import org.las.documents.domain.Source;
import org.las.documents.infrastructure.SourceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * LADM source records (Section 5.1 of docs/system-design.md): the legal basis — contract, court
 * decision, adjudication record, survey plan — that other modules cite when they change the
 * register.
 */
@Service
public class SourceService implements SourceCreator {

  private final SourceRepository sources;
  private final AuditRecorder auditRecorder;
  private final ObjectMapper objectMapper;

  public SourceService(
      SourceRepository sources, AuditRecorder auditRecorder, ObjectMapper objectMapper) {
    this.sources = sources;
    this.auditRecorder = auditRecorder;
    this.objectMapper = objectMapper;
  }

  @Override
  @Transactional
  public IssuedSource create(
      String sourceType,
      UUID documentId,
      String description,
      LocalDate issuedDate,
      String createdBy) {
    Source source = new Source(sourceType, documentId, description, issuedDate, createdBy);
    sources.save(source);

    auditRecorder.record(
        new DocumentAuditEvent(
            createdBy,
            "SOURCE_CREATED",
            "FRONT_OFFICE:CREATE_EDIT",
            "SOURCE",
            source.id().toString(),
            null,
            toJson(Map.of("sourceType", sourceType, "documentId", documentId.toString())),
            null,
            null));
    return new IssuedSource(source.id(), sourceType);
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      return null;
    }
  }
}
