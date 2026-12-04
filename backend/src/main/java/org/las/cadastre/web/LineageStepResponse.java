package org.las.cadastre.web;

import java.time.Instant;
import java.util.UUID;
import org.las.cadastre.domain.ParcelLineage;

public record LineageStepResponse(
    UUID parentId, UUID childId, String lineageType, UUID transactionId, Instant createdAt) {

  public static LineageStepResponse from(ParcelLineage edge) {
    return new LineageStepResponse(
        edge.parentId(),
        edge.childId(),
        edge.lineageType(),
        edge.transactionId(),
        edge.createdAt());
  }
}
