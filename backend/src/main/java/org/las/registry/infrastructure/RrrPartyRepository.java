package org.las.registry.infrastructure;

import java.util.List;
import java.util.UUID;
import org.las.registry.domain.RrrParty;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RrrPartyRepository extends JpaRepository<RrrParty, UUID> {

  List<RrrParty> findByRrrIdAndValidToIsNull(UUID rrrId);

  List<RrrParty> findByRrrId(UUID rrrId);
}
