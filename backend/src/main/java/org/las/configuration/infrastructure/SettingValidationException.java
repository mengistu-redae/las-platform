package org.las.configuration.infrastructure;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

public class SettingValidationException extends LasException {
  public SettingValidationException(String message) {
    super("SETTING_VALIDATION_FAILED", HttpStatus.BAD_REQUEST, message);
  }
}
