package org.las.configuration.application;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.las.configuration.api.ScopeContext;
import org.las.configuration.domain.SettingStatus;
import org.las.configuration.infrastructure.SettingValueRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * The typed accessor every other module reads settings through (Section 4.1: "Code reads settings
 * only through typed accessors"). Resolution: the most specific scope wins (SERVICE, then KEBELE,
 * then GLOBAL) among values ACTIVE at the current time. A value is cached once resolved and only
 * re-read on {@link org.las.configuration.api.SettingActivated}.
 */
@Service
public class SettingsService {

  private final SettingValueRepository values;
  private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

  public SettingsService(SettingValueRepository values) {
    this.values = values;
  }

  public Optional<String> get(String key, ScopeContext ctx) {
    String cacheKey = key + "|" + ctx.serviceCode() + "|" + ctx.kebeleCode();
    String cached = cache.get(cacheKey);
    if (cached != null) {
      return Optional.of(cached);
    }

    Optional<String> resolved = resolve(key, ctx);
    resolved.ifPresent(v -> cache.put(cacheKey, v));
    return resolved;
  }

  private Optional<String> resolve(String key, ScopeContext ctx) {
    if (ctx.serviceCode() != null) {
      var serviceValue = activeValue(key, "SERVICE", ctx.serviceCode());
      if (serviceValue.isPresent()) {
        return serviceValue;
      }
    }
    if (ctx.kebeleCode() != null) {
      var kebeleValue = activeValue(key, "KEBELE", ctx.kebeleCode());
      if (kebeleValue.isPresent()) {
        return kebeleValue;
      }
    }
    return activeValue(key, "GLOBAL", null);
  }

  private Optional<String> activeValue(String key, String scopeType, String scopeId) {
    return values
        .findByKeyAndScopeTypeAndScopeIdAndStatus(key, scopeType, scopeId, SettingStatus.ACTIVE)
        .map(org.las.configuration.domain.SettingValue::value);
  }

  @EventListener
  public void onSettingActivated(org.las.configuration.api.SettingActivated event) {
    cache.clear();
  }
}
