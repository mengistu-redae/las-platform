package org.las.documents.api;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Public API for creating LADM source records (Section 5.1: {@code LA_AdministrativeSource} /
 * {@code LA_SpatialSource} → {@code doc.source}). Used by {@code registry} and {@code cadastre} to
 * record the legal basis for a right, restriction or survey.
 */
public interface SourceCreator {

  IssuedSource create(
      String sourceType,
      UUID documentId,
      String description,
      LocalDate issuedDate,
      String createdBy);
}
