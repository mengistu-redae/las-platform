package org.las.configuration.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.las.configuration.api.ScopeContext;
import org.las.configuration.domain.SettingDefinition;
import org.las.configuration.infrastructure.SettingDefinitionRepository;
import org.las.configuration.infrastructure.SettingValueRepository;

/**
 * Covers the fallback a caller depends on before any admin has ever confirmed an override: reading
 * a setting that was only ever seeded (never configured) must still return its {@code
 * default_value}, not an empty result.
 */
class SettingsServiceTest {

  @Test
  void fallsBackToTheDefinitionsDefaultValueWhenNoOverrideIsActive() {
    SettingValueRepository values = mock(SettingValueRepository.class);
    SettingDefinitionRepository definitions = mock(SettingDefinitionRepository.class);
    when(values.findByKeyAndScopeTypeAndScopeIdAndStatus(any(), any(), any(), any()))
        .thenReturn(Optional.empty());
    when(definitions.findById("cadastre.parcel.overlap_tolerance_m2"))
        .thenReturn(
            Optional.of(
                new SettingDefinition(
                    "cadastre.parcel.overlap_tolerance_m2",
                    "NUMERIC",
                    "{\"type\": \"number\", \"minimum\": 0}",
                    "GLOBAL",
                    "LEGAL",
                    false,
                    "0.5",
                    "en",
                    "ti")));

    SettingsService service = new SettingsService(values, definitions);

    assertThat(service.get("cadastre.parcel.overlap_tolerance_m2", ScopeContext.global()))
        .contains("0.5");
  }

  @Test
  void returnsEmptyWhenNeitherAnOverrideNorADefinitionExists() {
    SettingValueRepository values = mock(SettingValueRepository.class);
    SettingDefinitionRepository definitions = mock(SettingDefinitionRepository.class);
    when(values.findByKeyAndScopeTypeAndScopeIdAndStatus(any(), any(), any(), any()))
        .thenReturn(Optional.empty());
    when(definitions.findById("unknown.key")).thenReturn(Optional.empty());

    SettingsService service = new SettingsService(values, definitions);

    assertThat(service.get("unknown.key", ScopeContext.global())).isEmpty();
  }
}
