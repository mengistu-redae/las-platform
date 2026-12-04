package org.las.registry.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.las.registry.domain.Rrr;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RrrRepository extends JpaRepository<Rrr, UUID> {

  Optional<Rrr> findByIdAndValidToIsNull(UUID id);

  List<Rrr> findByBaUnitId(UUID baUnitId);

  List<Rrr> findByBaUnitIdAndValidToIsNull(UUID baUnitId);
}
