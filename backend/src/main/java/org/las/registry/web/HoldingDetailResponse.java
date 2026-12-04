package org.las.registry.web;

import java.util.List;
import java.util.UUID;
import org.las.registry.application.HoldingDetail;

public record HoldingDetailResponse(
    BaUnitResponse baUnit, List<UUID> spatialUnitIds, List<RrrDetailResponse> rights) {
  public static HoldingDetailResponse from(HoldingDetail detail) {
    return new HoldingDetailResponse(
        BaUnitResponse.from(detail.baUnit()),
        detail.spatialUnitIds(),
        detail.rights().stream().map(RrrDetailResponse::from).toList());
  }
}
