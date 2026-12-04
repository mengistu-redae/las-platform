package org.las.party.infrastructure;

import java.util.List;
import java.util.UUID;
import org.las.party.domain.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMemberRepository extends JpaRepository<GroupMember, UUID> {

  List<GroupMember> findByMemberPartyIdAndRelationshipTypeAndValidToIsNull(
      UUID memberPartyId, String relationshipType);

  List<GroupMember> findByGroupPartyIdAndRelationshipTypeAndValidToIsNull(
      UUID groupPartyId, String relationshipType);
}
