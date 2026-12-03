package org.las.shared.api;

/**
 * The common shape every module's domain event carries so the {@code audit} module can record it
 * generically (Section 8.3 of docs/system-design.md). Implementations are recorded by calling
 * {@code audit}'s {@code AuditRecorder} directly, in the same transaction as the state change — not
 * published as an asynchronous event, since the audit row must commit atomically with it.
 */
public interface LasAuditEvent {

  String actorId();

  String action();

  String permission();

  String entityType();

  String entityId();

  String beforeJson();

  String afterJson();

  String reason();

  String decisionRef();
}
