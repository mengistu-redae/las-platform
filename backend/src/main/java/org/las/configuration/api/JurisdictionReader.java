package org.las.configuration.api;

import java.util.Optional;

/** Generic, cross-module access to this deployment's jurisdiction profile. */
public interface JurisdictionReader {

  Optional<JurisdictionProfile> current();
}
