package org.las.party.web;

import java.util.UUID;
import org.las.party.domain.Party;
import org.las.shared.api.PersonalData;
import org.las.shared.api.PersonalDataLevel;

/**
 * Masked level sees name only; ID numbers and contact details need Full (Section 8.1 of
 * docs/system-design.md).
 */
public record PartyResponse(
    UUID id,
    String partyType,
    @PersonalData(PersonalDataLevel.MASKED) String name,
    @PersonalData(PersonalDataLevel.FULL) String idNumber,
    @PersonalData(PersonalDataLevel.FULL) String phone,
    @PersonalData(PersonalDataLevel.FULL) String email,
    @PersonalData(PersonalDataLevel.FULL) String address,
    int version) {

  public static PartyResponse from(Party p) {
    return new PartyResponse(
        p.id(),
        p.partyType(),
        p.name(),
        p.idNumber(),
        p.phone(),
        p.email(),
        p.address(),
        p.version());
  }
}
