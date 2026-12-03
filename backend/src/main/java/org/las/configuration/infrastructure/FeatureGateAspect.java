package org.las.configuration.infrastructure;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.las.configuration.api.FeatureDisabledException;
import org.las.configuration.api.RequiresFeature;
import org.las.configuration.application.FeatureGate;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class FeatureGateAspect {

  private final FeatureGate featureGate;

  public FeatureGateAspect(FeatureGate featureGate) {
    this.featureGate = featureGate;
  }

  @Before("@annotation(requiresFeature)")
  public void checkFeature(RequiresFeature requiresFeature) {
    if (!featureGate.isEnabled(requiresFeature.value())) {
      throw new FeatureDisabledException(requiresFeature.value());
    }
  }
}
