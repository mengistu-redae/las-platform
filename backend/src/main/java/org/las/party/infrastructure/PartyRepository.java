package org.las.party.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.las.party.domain.Party;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartyRepository extends JpaRepository<Party, UUID> {

  Optional<Party> findByIdAndValidToIsNull(UUID id);

  @Query(
      "select p from Party p where p.validTo is null and "
          + "(lower(p.name) like lower(concat('%', :q, '%')) or p.idNumber = :q)")
  List<Party> search(@Param("q") String query);
}
