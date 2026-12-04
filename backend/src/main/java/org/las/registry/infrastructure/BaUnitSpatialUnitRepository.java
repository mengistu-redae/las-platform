package org.las.registry.infrastructure;

import java.util.List;
import java.util.UUID;
import org.las.registry.domain.BaUnitSpatialUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BaUnitSpatialUnitRepository
    extends JpaRepository<BaUnitSpatialUnit, BaUnitSpatialUnit.Id> {

  @Query("select l from BaUnitSpatialUnit l where l.id.baUnitId = :baUnitId and l.validTo is null")
  List<BaUnitSpatialUnit> findCurrentByBaUnitId(@Param("baUnitId") UUID baUnitId);

  @Query(
      "select l from BaUnitSpatialUnit l where l.id.spatialUnitId = :spatialUnitId "
          + "and l.validTo is null")
  List<BaUnitSpatialUnit> findCurrentBySpatialUnitId(@Param("spatialUnitId") UUID spatialUnitId);
}
