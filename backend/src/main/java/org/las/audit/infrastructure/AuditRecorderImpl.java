package org.las.audit.infrastructure;

import org.las.audit.api.AuditRecorder;
import org.las.shared.api.LasAuditEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AuditRecorderImpl implements AuditRecorder {

  private final AuditEventRepository repository;

  public AuditRecorderImpl(AuditEventRepository repository) {
    this.repository = repository;
  }

  @Override
  @Transactional(propagation = Propagation.MANDATORY)
  public void record(LasAuditEvent event) {
    java.time.Instant occurredAt = java.time.Instant.now();
    String actorRoles = currentActorRoles();
    String prevHash = repository.findLast().map(AuditEventEntity::hash).orElse(null);
    String canonicalPayload =
        AuditHasher.canonicalPayload(
            event.actorId(),
            actorRoles,
            event.action(),
            event.permission(),
            event.entityType(),
            event.entityId(),
            event.beforeJson(),
            event.afterJson(),
            event.reason(),
            event.decisionRef(),
            null,
            null,
            null,
            null,
            null,
            occurredAt);
    String hash = AuditHasher.hash(prevHash, canonicalPayload);

    repository.save(
        new AuditEventEntity(
            occurredAt,
            event.actorId(),
            actorRoles,
            event.action(),
            event.permission(),
            event.entityType(),
            event.entityId(),
            event.beforeJson(),
            event.afterJson(),
            event.reason(),
            event.decisionRef(),
            null,
            null,
            null,
            null,
            null,
            prevHash,
            hash));
  }

  private String currentActorRoles() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null) {
      return null;
    }
    return auth.getAuthorities().stream()
        .map(GrantedAuthority::getAuthority)
        .sorted()
        .reduce((a, b) -> a + "," + b)
        .orElse(null);
  }
}
