package org.las.configuration.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.las.configuration.domain.Feature;
import org.las.configuration.infrastructure.FeatureRepository;

class FeatureGateTest {

  @Test
  void unconfiguredFeatureDefaultsToEnabled() {
    FeatureRepository features = mock(FeatureRepository.class);
    when(features.findByKeyAndScopeTypeAndScopeIdAndStatus(any(), any(), any(), any()))
        .thenReturn(Optional.empty());

    assertThat(new FeatureGate(features).isEnabled("module.party")).isTrue();
  }

  @Test
  void disabledFeatureIsReportedAsDisabled() {
    FeatureRepository features = mock(FeatureRepository.class);
    Feature disabled =
        new Feature("module.adjudication", false, "GLOBAL", null, "admin1", "pilot scope");
    disabled.confirm("admin2");
    when(features.findByKeyAndScopeTypeAndScopeIdAndStatus(any(), any(), any(), any()))
        .thenReturn(Optional.of(disabled));

    assertThat(new FeatureGate(features).isEnabled("module.adjudication")).isFalse();
  }
}
