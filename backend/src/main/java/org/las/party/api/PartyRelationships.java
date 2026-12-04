package org.las.party.api;

import java.util.List;
import java.util.UUID;

/**
 * Cross-module queries over party relationships (Section 5.1: {@code LA_GroupParty} — "spouses,
 * heirs, associations"). Used by {@code registry} for the joint-spousal default (Section 5.3).
 */
public interface PartyRelationships {

  /** The party's spouse(s), found via their active SPOUSE {@code group_member} link, if any. */
  List<UUID> spousesOf(UUID partyId);
}
