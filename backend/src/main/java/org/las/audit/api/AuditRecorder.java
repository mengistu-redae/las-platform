package org.las.audit.api;

import org.las.shared.api.LasAuditEvent;

/**
 * Public API of the {@code audit} module. Other modules call this directly, in their own
 * transaction, when they change state — not via an asynchronous event, since Section 8.3 requires
 * the audit row to commit atomically with the change it records.
 */
public interface AuditRecorder {

  void record(LasAuditEvent event);
}
