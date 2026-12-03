package org.las.audit.infrastructure;

import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AuditEventRepository extends JpaRepository<AuditEventEntity, Long> {

  @Query("select e from AuditEventEntity e order by e.seq desc")
  java.util.List<AuditEventEntity> findLatest(Pageable pageable);

  default Optional<AuditEventEntity> findLast() {
    return findLatest(org.springframework.data.domain.PageRequest.of(0, 1)).stream().findFirst();
  }

  java.util.List<AuditEventEntity> findAllByOrderBySeqAsc();
}
