package org.las.configuration.infrastructure;

import org.las.configuration.domain.SettingDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SettingDefinitionRepository extends JpaRepository<SettingDefinition, String> {}
