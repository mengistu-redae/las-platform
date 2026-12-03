package org.las.references.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.las.references.domain.Reference;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReferenceRepository extends JpaRepository<Reference, UUID> {
  Optional<Reference> findByQrToken(String qrToken);

  Optional<Reference> findByRefNo(String refNo);
}
