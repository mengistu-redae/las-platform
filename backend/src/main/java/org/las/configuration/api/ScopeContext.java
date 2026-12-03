package org.las.configuration.api;

/**
 * The caller's context for setting resolution: the most specific scope wins — SERVICE, then KEBELE,
 * then GLOBAL (Section 4.1) — among values ACTIVE at the current time.
 */
public record ScopeContext(String serviceCode, String kebeleCode) {

  public static ScopeContext global() {
    return new ScopeContext(null, null);
  }

  public static ScopeContext forService(String serviceCode) {
    return new ScopeContext(serviceCode, null);
  }

  public static ScopeContext forKebele(String kebeleCode) {
    return new ScopeContext(null, kebeleCode);
  }
}
