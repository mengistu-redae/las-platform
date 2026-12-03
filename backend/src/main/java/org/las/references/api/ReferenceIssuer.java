package org.las.references.api;

import java.util.UUID;

/** Public API of the {@code references} module (Section 9.4 of docs/system-design.md). */
public interface ReferenceIssuer {

  IssuedReference issue(String refType, String entityType, UUID entityId, String issuedBy);
}
