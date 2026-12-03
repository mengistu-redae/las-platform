package org.las.configuration.application;

import org.las.shared.api.LasException;
import org.springframework.http.HttpStatus;

/** A confirmation was attempted by the same user who proposed the change (Section 4.1). */
public class SelfConfirmationException extends LasException {
  public SelfConfirmationException(String message) {
    super("SETTING_CONFIRMATION_SAME_USER", HttpStatus.CONFLICT, message);
  }
}
