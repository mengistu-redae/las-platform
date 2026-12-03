package org.las.references.application;

import org.las.shared.api.LasAuditEvent;

record ReferenceAuditEvent(
    String actorId,
    String action,
    String permission,
    String entityType,
    String entityId,
    String beforeJson,
    String afterJson,
    String reason,
    String decisionRef)
    implements LasAuditEvent {}
