package org.las.registry.web;

import java.time.Instant;
import java.util.UUID;
import org.las.registry.domain.Rrr;

public record RrrResponse(
    UUID id, UUID baUnitId, String rrrClass, String rrrType, int version, Instant validTo) {
  public static RrrResponse from(Rrr rrr) {
    return new RrrResponse(
        rrr.id(), rrr.baUnitId(), rrr.rrrClass(), rrr.rrrType(), rrr.version(), rrr.validTo());
  }
}
