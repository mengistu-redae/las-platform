package org.las.configuration.api;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/** A feature-gated operation was attempted while its feature is off (Section 4.1). */
public class FeatureDisabledException extends LasException {
  public FeatureDisabledException(String featureKey) {
    super("FEATURE_DISABLED", HttpStatus.FORBIDDEN, "Feature disabled: " + featureKey);
  }
}
