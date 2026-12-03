package org.las.documents.infrastructure;

import java.util.UUID;
import org.las.documents.domain.Source;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceRepository extends JpaRepository<Source, UUID> {}
