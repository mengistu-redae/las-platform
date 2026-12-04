package org.las.cadastre.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.las.cadastre.domain.SpatialUnit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpatialUnitRepository extends JpaRepository<SpatialUnit, UUID> {

  Optional<SpatialUnit> findByIdAndValidToIsNull(UUID id);

  @Query(
      "select su from SpatialUnit su where su.validTo is null and su.kebeleCode = :kebeleCode "
          + "and (lower(su.localParcelNo) like lower(concat('%', :q, '%')) "
          + "or lower(su.nationalParcelId) like lower(concat('%', :q, '%')))")
  List<SpatialUnit> searchByKebeleAndText(
      @Param("kebeleCode") String kebeleCode, @Param("q") String q);

  @Query(
      "select su from SpatialUnit su where su.validTo is null "
          + "and (lower(su.localParcelNo) like lower(concat('%', :q, '%')) "
          + "or lower(su.nationalParcelId) like lower(concat('%', :q, '%')))")
  List<SpatialUnit> searchByText(@Param("q") String q);

  @Query("select su from SpatialUnit su where su.validTo is null and su.kebeleCode = :kebeleCode")
  List<SpatialUnit> findCurrentByKebele(@Param("kebeleCode") String kebeleCode);

  @Query("select su from SpatialUnit su where su.validTo is null")
  List<SpatialUnit> findAllCurrent();
}
