package org.las.configuration.application;

import org.las.shared.api.LasAuditEvent;

record ConfigurationAuditEvent(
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
