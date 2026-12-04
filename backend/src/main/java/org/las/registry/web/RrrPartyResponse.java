package org.las.registry.web;

import java.time.Instant;
import java.util.UUID;
import org.las.registry.domain.RrrParty;

public record RrrPartyResponse(
    UUID id,
    UUID partyId,
    String role,
    Integer shareNum,
    Integer shareDen,
    Instant validFrom,
    Instant validTo) {
  public static RrrPartyResponse from(RrrParty party) {
    return new RrrPartyResponse(
        party.id(),
        party.partyId(),
        party.role(),
        party.shareNum(),
        party.shareDen(),
        party.validFrom(),
        party.validTo());
  }
}
