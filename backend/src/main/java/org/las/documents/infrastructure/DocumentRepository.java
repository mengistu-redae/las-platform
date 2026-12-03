package org.las.documents.infrastructure;

import java.util.UUID;
import org.las.documents.domain.Document;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentRepository extends JpaRepository<Document, UUID> {}
