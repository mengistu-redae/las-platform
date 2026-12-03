package org.las.configuration.api;

public record FeatureToggled(String key, String scopeType, String scopeId, boolean enabled) {}
