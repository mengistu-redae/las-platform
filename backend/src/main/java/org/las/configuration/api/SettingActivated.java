package org.las.configuration.api;

/** Published when a proposed setting value is confirmed and becomes ACTIVE (Section 4.1). */
public record SettingActivated(String key, String scopeType, String scopeId) {}
