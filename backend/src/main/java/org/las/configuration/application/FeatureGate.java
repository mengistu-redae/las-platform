package org.las.configuration.application;

import org.las.configuration.domain.SettingStatus;
import org.las.configuration.infrastructure.FeatureRepository;
import org.springframework.stereotype.Service;

/** Resolves whether a feature is currently enabled. Unconfigured features default to enabled. */
@Service
public class FeatureGate {

  private final FeatureRepository features;

  public FeatureGate(FeatureRepository features) {
    this.features = features;
  }

  public boolean isEnabled(String key) {
    return features
        .findByKeyAndScopeTypeAndScopeIdAndStatus(key, "GLOBAL", null, SettingStatus.ACTIVE)
        .map(org.las.configuration.domain.Feature::enabled)
        .orElse(true);
  }
}
