package org.las.party.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import org.las.audit.api.AuditRecorder;
import org.las.party.api.PartyRelationships;
import org.las.party.domain.GroupMember;
import org.las.party.domain.Party;
import org.las.party.infrastructure.GroupMemberRepository;
import org.las.party.infrastructure.PartyRepository;
import org.las.shared.api.VersioningHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Party CRUD, versioned (Section 5.1 / 5.3 of docs/system-design.md). */
@Service
public class PartyService implements PartyRelationships {

  private static final String SPOUSE = "SPOUSE";

  private final PartyRepository parties;
  private final GroupMemberRepository groupMembers;
  private final VersioningHelper<Party> versioningHelper;
  private final AuditRecorder auditRecorder;
  private final ObjectMapper objectMapper;

  public PartyService(
      PartyRepository parties,
      GroupMemberRepository groupMembers,
      VersioningHelper<Party> versioningHelper,
      AuditRecorder auditRecorder,
      ObjectMapper objectMapper) {
    this.parties = parties;
    this.groupMembers = groupMembers;
    this.versioningHelper = versioningHelper;
    this.auditRecorder = auditRecorder;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public Party create(
      String partyType,
      String name,
      String idNumber,
      String phone,
      String email,
      String address,
      String createdBy) {
    Party party = new Party(partyType, name, idNumber, phone, email, address, createdBy);
    parties.save(party);

    auditRecorder.record(
        new PartyAuditEvent(
            createdBy,
            "PARTY_CREATED",
            "FRONT_OFFICE:CREATE_EDIT",
            "PARTY",
            party.id().toString(),
            null,
            toJson(party),
            null,
            null));
    return party;
  }

  @Transactional
  public Party update(
      UUID id,
      String name,
      String idNumber,
      String phone,
      String email,
      String address,
      String updatedBy) {
    Party current =
        parties
            .findByIdAndValidToIsNull(id)
            .orElseThrow(() -> new IllegalArgumentException("Unknown party"));
    Party next = current.nextVersion(name, idNumber, phone, email, address);

    versioningHelper.replace(current, Party::close, next, parties::save);

    auditRecorder.record(
        new PartyAuditEvent(
            updatedBy,
            "PARTY_UPDATED",
            "FRONT_OFFICE:CREATE_EDIT",
            "PARTY",
            id.toString(),
            toJson(current),
            toJson(next),
            null,
            null));
    return next;
  }

  public List<Party> search(String query) {
    return parties.search(query);
  }

  public Party get(UUID id) {
    return parties
        .findByIdAndValidToIsNull(id)
        .orElseThrow(() -> new IllegalArgumentException("Unknown party"));
  }

  @Override
  public List<UUID> spousesOf(UUID partyId) {
    return groupMembers
        .findByMemberPartyIdAndRelationshipTypeAndValidToIsNull(partyId, SPOUSE)
        .stream()
        .flatMap(
            membership ->
                groupMembers
                    .findByGroupPartyIdAndRelationshipTypeAndValidToIsNull(
                        membership.groupPartyId(), SPOUSE)
                    .stream())
        .map(GroupMember::memberPartyId)
        .filter(id -> !id.equals(partyId))
        .distinct()
        .toList();
  }

  @Transactional
  public GroupMember addMember(
      UUID groupPartyId,
      UUID memberPartyId,
      String relationshipType,
      Integer shareNum,
      Integer shareDen) {
    GroupMember member =
        new GroupMember(groupPartyId, memberPartyId, relationshipType, shareNum, shareDen);
    return groupMembers.save(member);
  }

  private String toJson(Party party) {
    try {
      return objectMapper.writeValueAsString(
          new PartySnapshot(
              party.name(), party.idNumber(), party.phone(), party.email(), party.address()));
    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
      return null;
    }
  }

  private record PartySnapshot(
      String name, String idNumber, String phone, String email, String address) {}
}
