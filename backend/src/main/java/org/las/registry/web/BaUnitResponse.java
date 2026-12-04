package org.las.registry.web;

import java.util.UUID;
import org.las.registry.domain.BaUnit;

public record BaUnitResponse(UUID id, String holdingNo, String holdingStatus) {
  public static BaUnitResponse from(BaUnit baUnit) {
    return new BaUnitResponse(baUnit.id(), baUnit.holdingNo(), baUnit.holdingStatus());
  }
}
