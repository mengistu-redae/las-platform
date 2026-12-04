package org.las.registry.web;

import java.util.List;
import org.las.registry.application.RrrDetail;

public record RrrDetailResponse(RrrResponse rrr, List<RrrPartyResponse> holders) {
  public static RrrDetailResponse from(RrrDetail detail) {
    return new RrrDetailResponse(
        RrrResponse.from(detail.rrr()),
        detail.holders().stream().map(RrrPartyResponse::from).toList());
  }
}
