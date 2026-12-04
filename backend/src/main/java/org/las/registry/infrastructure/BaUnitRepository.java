package org.las.registry.infrastructure;

import java.util.UUID;
import org.las.registry.domain.BaUnit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BaUnitRepository extends JpaRepository<BaUnit, UUID> {}
