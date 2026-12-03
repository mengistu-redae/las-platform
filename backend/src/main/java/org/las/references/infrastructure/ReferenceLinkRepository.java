package org.las.references.infrastructure;

import java.util.List;
import java.util.UUID;
import org.las.references.domain.ReferenceLink;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReferenceLinkRepository extends JpaRepository<ReferenceLink, UUID> {
  List<ReferenceLink> findByReferenceId(UUID referenceId);
}
