package org.las.configuration.web;

import java.util.UUID;
import org.las.configuration.domain.Feature;

public record FeatureResponse(
    UUID id, String key, boolean enabled, String scopeType, String scopeId, String status) {

  public static FeatureResponse from(Feature f) {
    return new FeatureResponse(
        f.id(), f.key(), f.enabled(), f.scopeType(), f.scopeId(), f.status().name());
  }
}
