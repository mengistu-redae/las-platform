package org.las.configuration.application;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/** A core module can never be disabled (Section 4.1). */
public class CoreModuleException extends LasException {
  public CoreModuleException(String key) {
    super(
        "CORE_MODULE_CANNOT_BE_DISABLED",
        HttpStatus.CONFLICT,
        "Cannot disable core module: " + key);
  }
}
