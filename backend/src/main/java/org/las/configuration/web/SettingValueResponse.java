package org.las.configuration.web;

import java.util.UUID;
import org.las.configuration.domain.SettingValue;

public record SettingValueResponse(
    UUID id,
    String key,
    String scopeType,
    String scopeId,
    String value,
    int version,
    String status,
    String proposedBy,
    String confirmedBy) {

  public static SettingValueResponse from(SettingValue v) {
    return new SettingValueResponse(
        v.id(),
        v.key(),
        v.scopeType(),
        v.scopeId(),
        v.value(),
        v.version(),
        v.status().name(),
        v.proposedBy(),
        v.confirmedBy());
  }
}
