package org.las.registry.web;

import java.util.List;
import org.las.registry.application.RegistryHistory;

public record RegistryHistoryResponse(List<RrrResponse> rrrs, List<RrrPartyResponse> rrrParties) {
  public static RegistryHistoryResponse from(RegistryHistory history) {
    return new RegistryHistoryResponse(
        history.rrrs().stream().map(RrrResponse::from).toList(),
        history.rrrParties().stream().map(RrrPartyResponse::from).toList());
  }
}
