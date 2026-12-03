package org.las.configuration.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.las.configuration.domain.SettingStatus;
import org.las.configuration.domain.SettingValue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingValueRepository extends JpaRepository<SettingValue, UUID> {

  Optional<SettingValue> findByKeyAndScopeTypeAndScopeIdAndStatus(
      String key, String scopeType, String scopeId, SettingStatus status);

  List<SettingValue> findByKeyAndStatus(String key, SettingStatus status);
}
