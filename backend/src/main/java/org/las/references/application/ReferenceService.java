package org.las.references.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.las.audit.api.AuditRecorder;
import org.las.references.api.IssuedReference;
import org.las.references.api.ReferenceIssuer;
import org.las.references.domain.Reference;
import org.las.references.domain.ReferenceLink;
import org.las.references.infrastructure.QrTokenGenerator;
import org.las.references.infrastructure.ReferenceLinkRepository;
import org.las.references.infrastructure.ReferenceRepository;
import org.las.references.infrastructure.ReferenceSequence;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The single source of reference numbers and QR tokens (Section 9.4 of docs/system-design.md). M3
 * only issues {@code DOCUMENT}-type references; the application-reservation/QMS flow is M6.
 */
@Service
public class ReferenceService implements ReferenceIssuer {

  private static final Map<String, String> TYPE_PREFIXES =
      Map.of(
          "DOCUMENT", "DOC",
          "ARCHIVE_FILE", "FILE",
          "RECEIPT", "RCP",
          "NOTICE", "NTC",
          "CERTIFICATE", "CERT",
          "APPLICATION", "APP");

  private static final Map<String, String> PUBLIC_LEVELS =
      Map.of(
          "DOCUMENT", "NONE",
          "ARCHIVE_FILE", "NONE",
          "RECEIPT", "LIMITED",
          "NOTICE", "LIMITED",
          "CERTIFICATE", "LIMITED",
          "APPLICATION", "LIMITED");

  private final ReferenceRepository references;
  private final ReferenceLinkRepository links;
  private final ReferenceSequence sequence;
  private final QrTokenGenerator qrTokens;
  private final AuditRecorder auditRecorder;
  private final ObjectMapper objectMapper;

  public ReferenceService(
      ReferenceRepository references,
      ReferenceLinkRepository links,
      ReferenceSequence sequence,
      QrTokenGenerator qrTokens,
      AuditRecorder auditRecorder,
      ObjectMapper objectMapper) {
    this.references = references;
    this.links = links;
    this.sequence = sequence;
    this.qrTokens = qrTokens;
    this.auditRecorder = auditRecorder;
    this.objectMapper = objectMapper;
  }

  @Override
  @Transactional
  public IssuedReference issue(String refType, String entityType, UUID entityId, String issuedBy) {
    Reference reference = issueReference(refType, entityType, entityId, issuedBy);
    return new IssuedReference(reference.id(), reference.refNo(), reference.qrToken());
  }

  @Transactional
  public Reference issueReference(
      String refType, String entityType, UUID entityId, String issuedBy) {
    String prefix = TYPE_PREFIXES.getOrDefault(refType, refType);
    int year = Year.now().getValue();
    long seq = sequence.next(refType, year);
    String refNo = ReferenceNumberFormat.format(prefix, year, seq);
    String qrToken = qrTokens.generate();

    Reference reference =
        new Reference(
            refNo,
            refType,
            qrToken,
            PUBLIC_LEVELS.getOrDefault(refType, "NONE"),
            entityType,
            entityId,
            issuedBy);
    references.save(reference);

    if (entityType != null && entityId != null) {
      links.save(new ReferenceLink(reference.id(), entityType, entityId, "SUBJECT", issuedBy));
    }

    auditRecorder.record(
        new ReferenceAuditEvent(
            issuedBy,
            "REFERENCE_ISSUED",
            null,
            "REFERENCE",
            reference.id().toString(),
            null,
            toJson(Map.of("refNo", refNo)),
            null,
            null));
    return reference;
  }

  private String toJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
      return null;
    }
  }

  public Optional<Reference> resolve(String qrToken) {
    return references.findByQrToken(qrToken);
  }

  public Optional<Reference> findByRefNo(String refNo) {
    return references.findByRefNo(refNo);
  }

  public List<ReferenceLink> linksOf(UUID referenceId) {
    return links.findByReferenceId(referenceId);
  }
}
