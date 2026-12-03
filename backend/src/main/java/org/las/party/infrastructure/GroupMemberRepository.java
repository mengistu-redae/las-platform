package org.las.party.infrastructure;

import java.util.UUID;
import org.las.party.domain.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMemberRepository extends JpaRepository<GroupMember, UUID> {}
