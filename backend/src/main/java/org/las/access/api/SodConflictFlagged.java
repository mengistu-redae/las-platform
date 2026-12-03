package org.las.access.api;

import java.util.UUID;

/**
 * A conditional (not prohibited) SoD pair was allowed with its compensating control acknowledged.
 */
public record SodConflictFlagged(UUID assignmentId, int sodRuleId, String controlCode) {}
