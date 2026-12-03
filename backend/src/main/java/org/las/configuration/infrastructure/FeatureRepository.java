package org.las.configuration.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.las.configuration.domain.Feature;
import org.las.configuration.domain.SettingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeatureRepository extends JpaRepository<Feature, UUID> {

  Optional<Feature> findByKeyAndScopeTypeAndScopeIdAndStatus(
      String key, String scopeType, String scopeId, SettingStatus status);
}
