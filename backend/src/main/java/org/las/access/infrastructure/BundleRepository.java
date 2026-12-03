package org.las.access.infrastructure;

import org.las.access.domain.Bundle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BundleRepository extends JpaRepository<Bundle, String> {}
