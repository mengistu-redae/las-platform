package org.las.configuration.api;

import java.util.Optional;

/**
 * The typed-accessor read side other modules use to read business values (Section 4.1 of
 * docs/system-design.md: "Code reads settings only through typed accessors").
 */
public interface SettingsReader {

  Optional<String> get(String key, ScopeContext ctx);
}
