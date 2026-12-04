package org.las.cadastre.infrastructure;

import java.util.List;
import java.util.UUID;
import org.las.cadastre.domain.ParcelLineage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParcelLineageRepository extends JpaRepository<ParcelLineage, UUID> {

  List<ParcelLineage> findByParentId(UUID parentId);

  List<ParcelLineage> findByChildId(UUID childId);
}
